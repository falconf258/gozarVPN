package app.gozarvpn.android.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.net.Proxy
import java.net.ServerSocket
import kotlin.concurrent.thread

class AppUpdateResumeTest {
    /** A link that drops every response after 300 KB: each try continues the .part where it stopped. */
    @Test fun continuesAfterDrops() {
        val blob = ByteArray(1_000_000) { (it * 31).toByte() }
        var ranged = 0
        val srv = ServerSocket(0)
        thread(isDaemon = true) {
            while (!srv.isClosed) {
                val s = runCatching { srv.accept() }.getOrNull() ?: break
                s.use {
                    val head = s.getInputStream().bufferedReader().let { r -> generateSequence { r.readLine() }.takeWhile { l -> l.isNotEmpty() }.toList() }
                    val from = head.firstOrNull { l -> l.startsWith("Range:", true) }?.substringAfter("bytes=")?.removeSuffix("-")?.trim()?.toInt() ?: 0
                    if (from > 0) ranged++
                    val o = s.getOutputStream()
                    o.write("HTTP/1.1 ${if (from > 0) "206 Partial Content" else "200 OK"}\r\nContent-Length: ${blob.size - from}\r\nConnection: close\r\n\r\n".toByteArray())
                    o.write(blob, from, minOf(300_000, blob.size - from)) // then the link "drops"
                    o.flush()
                }
            }
        }
        try {
            val part = File.createTempFile("upd", ".part")
            val url = "http://127.0.0.1:${srv.localPort}/f"
            var tries = 0
            while (part.length() < blob.size && tries < 8) {
                tries++
                runCatching { AppUpdate.fetchInto(url, part, Proxy.NO_PROXY, blob.size.toLong(), {}, { false }) }
            }
            assertArrayEquals(blob, part.readBytes())
            assertEquals(4, tries)
            assertEquals(3, ranged)
            part.delete()
        } finally { srv.close() }
    }
}
