package app.gozarvpn.android.data

import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.nio.ByteBuffer
import java.security.cert.X509Certificate
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLEngine
import javax.net.ssl.SSLEngineResult
import javax.net.ssl.SSLEngineResult.HandshakeStatus
import javax.net.ssl.SSLException
import javax.net.ssl.SSLPeerUnverifiedException

/**
 * One HTTPS request with a fragmented TLS ClientHello. Iranian lines drop the TLS handshake to
 * api.cloudflareclient.com by its SNI; when the ClientHello is cut into many small TLS records the
 * filter misses the name (tested on a real Iranian line on 2026-12-08: plain TLS timed out, record
 * fragments answered in ~0.4 s). An SSLEngine is used so the bytes on the wire are ours to cut;
 * the certificate chain and host name are still fully verified.
 */
object FragTls {
    class Response(val code: Int, val body: String)

    // Known addresses of api.cloudflareclient.com, used when DNS gives nothing.
    private val FALLBACK_IPS = mapOf("api.cloudflareclient.com" to listOf("162.159.143.174", "172.66.3.170"))
    private val EMPTY: ByteBuffer = ByteBuffer.allocate(0)

    /** Blocking. Tries each IPv4 address of the host in turn. */
    fun request(url: String, method: String, headers: Map<String, String>, body: ByteArray?, ips: List<String>? = null): Response {
        val u = URL(url)
        val errors = mutableListOf<String>()
        for (ip in ips ?: addresses(u.host)) {
            try {
                return requestVia(ip, u.host, u.file.ifEmpty { "/" }, method, headers, body)
            } catch (e: Exception) {
                errors += "$ip: ${e.javaClass.simpleName}: ${e.message}"
            }
        }
        throw IOException("fragmented TLS failed (${errors.joinToString("; ").ifEmpty { "no address" }})")
    }

    private fun addresses(host: String): List<String> {
        val dns = runCatching { InetAddress.getAllByName(host).filterIsInstance<Inet4Address>().mapNotNull { it.hostAddress } }
            .getOrDefault(emptyList())
        return (dns + FALLBACK_IPS[host].orEmpty()).distinct()
    }

    /** Re-cuts a ClientHello record into 1..7-byte records over the first 100 bytes (where the SNI sits), then 200-byte records. */
    private fun writeFragmented(out: OutputStream, b: ByteArray) {
        val len = if (b.size >= 5) ((b[3].toInt() and 0xff) shl 8) or (b[4].toInt() and 0xff) else -1
        if (b[0].toInt() != 0x16 || len < 0 || b.size < 5 + len) { out.write(b); out.flush(); return }
        val all = ByteArrayOutputStream()
        var i = 0
        while (i < len) {
            val n = minOf(len - i, if (i < 100) 1 + (i % 7) else 200)
            all.write(byteArrayOf(0x16, b[1], b[2], (n shr 8).toByte(), (n and 0xff).toByte()))
            all.write(b, 5 + i, n)
            i += n
        }
        all.write(b, 5 + len, b.size - 5 - len)
        val bytes = all.toByteArray()
        val cut = minOf(60, bytes.size)
        out.write(bytes, 0, cut); out.flush()
        Thread.sleep(20)
        out.write(bytes, cut, bytes.size - cut); out.flush()
    }

    private class Conn(val engine: SSLEngine, val ins: InputStream, val outs: OutputStream) {
        val netIn: ByteBuffer = ByteBuffer.allocate(engine.session.packetBufferSize).apply { flip() }
        val netOut: ByteBuffer = ByteBuffer.allocate(engine.session.packetBufferSize)
        var appIn: ByteBuffer = ByteBuffer.allocate(engine.session.applicationBufferSize)
        val received = ByteArrayOutputStream()
        var firstWrite = true

        fun wrap(src: ByteBuffer): SSLEngineResult {
            val r = engine.wrap(src, netOut)
            netOut.flip()
            val b = ByteArray(netOut.remaining()); netOut.get(b); netOut.clear()
            if (b.isNotEmpty()) {
                if (firstWrite) { firstWrite = false; writeFragmented(outs, b) } else { outs.write(b); outs.flush() }
            }
            return r
        }

        /** Unwraps one step, reading from the socket as needed; decrypted bytes go to [received]. */
        fun unwrap(): SSLEngineResult {
            while (true) {
                val r = engine.unwrap(netIn, appIn)
                if (appIn.position() > 0) { received.write(appIn.array(), 0, appIn.position()); appIn.clear() }
                when (r.status) {
                    SSLEngineResult.Status.BUFFER_UNDERFLOW -> {
                        netIn.compact()
                        val n = ins.read(netIn.array(), netIn.position(), netIn.remaining())
                        if (n > 0) netIn.position(netIn.position() + n)
                        netIn.flip()
                        if (n < 0) throw EOFException("connection closed")
                    }
                    SSLEngineResult.Status.BUFFER_OVERFLOW -> appIn = ByteBuffer.allocate(appIn.capacity() * 2)
                    else -> return r
                }
            }
        }

        fun runTasks() { while (true) (engine.delegatedTask ?: return).run() }
    }

    private fun requestVia(ip: String, host: String, path: String, method: String, headers: Map<String, String>, body: ByteArray?): Response {
        Socket().use { s ->
            s.connect(InetSocketAddress(ip, 443), 8000)
            s.soTimeout = 10000
            s.tcpNoDelay = true
            val engine = SSLContext.getDefault().createSSLEngine(host, 443)
            engine.useClientMode = true
            engine.sslParameters = engine.sslParameters.apply {
                serverNames = listOf(SNIHostName(host))
                endpointIdentificationAlgorithm = "HTTPS"
            }
            val c = Conn(engine, s.getInputStream(), s.getOutputStream())

            engine.beginHandshake()
            var hs = engine.handshakeStatus
            while (hs != HandshakeStatus.FINISHED && hs != HandshakeStatus.NOT_HANDSHAKING) {
                hs = when (hs) {
                    HandshakeStatus.NEED_WRAP -> c.wrap(EMPTY).also { if (it.status == SSLEngineResult.Status.CLOSED) throw SSLException("closed during handshake") }.handshakeStatus
                    HandshakeStatus.NEED_TASK -> { c.runTasks(); engine.handshakeStatus }
                    else -> c.unwrap().also { if (it.status == SSLEngineResult.Status.CLOSED) throw SSLException("closed during handshake") }.handshakeStatus
                }
                if (hs == HandshakeStatus.NEED_TASK) { c.runTasks(); hs = engine.handshakeStatus }
            }
            // second, explicit host name check (in case the engine ignores endpointIdentificationAlgorithm)
            if (!certMatches(host, engine.session.peerCertificates.firstOrNull() as? X509Certificate))
                throw SSLPeerUnverifiedException("certificate does not match $host")

            val head = buildString {
                append("$method $path HTTP/1.1\r\nHost: $host\r\n")
                headers.forEach { (k, v) -> append("$k: $v\r\n") }
                append("Content-Length: ${body?.size ?: 0}\r\nAccept-Encoding: identity\r\nConnection: close\r\n\r\n")
            }
            val req = ByteBuffer.wrap(head.toByteArray() + (body ?: ByteArray(0)))
            while (req.hasRemaining()) if (c.wrap(req).status == SSLEngineResult.Status.CLOSED) throw SSLException("closed while sending")

            c.received.reset()
            while (true) {
                parse(c.received.toByteArray(), eof = false)?.let { return it }
                val r = try { c.unwrap() } catch (e: EOFException) { break }
                if (r.status == SSLEngineResult.Status.CLOSED) break
                if (r.handshakeStatus == HandshakeStatus.NEED_TASK) c.runTasks()
                if (engine.handshakeStatus == HandshakeStatus.NEED_WRAP) c.wrap(EMPTY)
            }
            return parse(c.received.toByteArray(), eof = true) ?: throw IOException("incomplete HTTP response (${c.received.size()} bytes)")
        }
    }

    /** dNSName SANs of the leaf certificate; "*.example.com" matches one label. */
    internal fun certMatches(host: String, cert: X509Certificate?): Boolean {
        val h = host.lowercase()
        return cert?.subjectAlternativeNames.orEmpty().any { san ->
            if (san[0] != 2) return@any false
            val n = (san[1] as? String)?.lowercase() ?: return@any false
            n == h || (n.startsWith("*.") && h.endsWith(n.substring(1)) && h.indexOf('.') == h.length - n.length + 1)
        }
    }

    /** Parses an HTTP/1.1 response; null while it is not complete yet. */
    private fun parse(b: ByteArray, eof: Boolean): Response? {
        val sep = indexOf(b, "\r\n\r\n".toByteArray(), 0)
        if (sep < 0) return null
        val lines = String(b, 0, sep, Charsets.ISO_8859_1).split("\r\n")
        val code = lines[0].split(" ").getOrNull(1)?.toIntOrNull() ?: throw IOException("bad status line: ${lines[0].take(60)}")
        val h = lines.drop(1).mapNotNull { l -> l.indexOf(':').takeIf { it > 0 }?.let { l.substring(0, it).trim().lowercase() to l.substring(it + 1).trim() } }.toMap()
        val start = sep + 4
        val bodyBytes: ByteArray = when {
            h["transfer-encoding"]?.contains("chunked", true) == true -> dechunk(b, start) ?: return if (eof) throw IOException("truncated chunked body") else null
            h["content-length"] != null -> {
                val n = h["content-length"]!!.toInt()
                if (b.size - start < n) return if (eof) throw IOException("truncated body") else null
                b.copyOfRange(start, start + n)
            }
            eof -> b.copyOfRange(start, b.size)
            else -> return null
        }
        return Response(code, String(bodyBytes, Charsets.UTF_8))
    }

    private fun dechunk(b: ByteArray, from: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        var p = from
        while (true) {
            val eol = indexOf(b, "\r\n".toByteArray(), p)
            if (eol < 0) return null
            val size = String(b, p, eol - p, Charsets.ISO_8859_1).substringBefore(';').trim().toInt(16)
            p = eol + 2
            if (size == 0) return out.toByteArray()
            if (b.size < p + size + 2) return null
            out.write(b, p, size)
            p += size + 2
        }
    }

    private fun indexOf(b: ByteArray, pat: ByteArray, from: Int): Int {
        outer@ for (i in from..b.size - pat.size) {
            for (j in pat.indices) if (b[i + j] != pat[j]) continue@outer
            return i
        }
        return -1
    }
}
