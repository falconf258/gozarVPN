package app.gozarvpn.android.data

import android.content.Context
import kotlinx.serialization.json.*
import java.io.File

/**
 * Finds WARP endpoints that work on this network with WARPSCOUT 0.19.0 (MIT, jniLibs/arm64-v8a/libwarpscout.so).
 * It scans with the keys of the app's own WARP config, so nothing is registered. The account file
 * (private key) lives in a private cache folder only while the scan runs. Only Cloudflare's WARP
 * addresses are contacted: the GitHub version check is skipped through a fresh version cache file.
 * Must run with the VPN off, otherwise it would measure the tunnel, not this network.
 */
class WarpScan {
    @kotlinx.serialization.Serializable
    data class Hit(
        val endpoint: String, val node: String?, val city: String?,
        val pingMs: Double?, val tunPingMs: Double?, val lossPct: Double?,
    )

    class Result(val total: Int, val working: List<Hit>, val torn: Int, val conf: String?)

    @Volatile private var proc: Process? = null
    @Volatile private var cancelled = false

    fun cancel(): Boolean {
        val p = proc ?: return false
        cancelled = true
        runCatching { p.destroy() }
        return true
    }

    /** Blocking: call from Dispatchers.IO. [warpJson] is a stored sing-box WARP wireguard endpoint. */
    fun run(ctx: Context, warpJson: String, onProgress: (phase: String, done: Int, total: Int) -> Unit, onHit: (Hit) -> Unit): Result {
        val bin = File(ctx.applicationInfo.nativeLibraryDir, "libwarpscout.so")
        if (!bin.exists()) error("اسکنر WARP فقط در نسخه‌ی arm64 (گوشی‌های ۶۴ بیتی) هست.")
        val dir = File(ctx.cacheDir, "warpscan").apply { deleteRecursively(); mkdirs() }
        val acct = File(dir, "account.json").apply { writeText(account(warpJson).toString()) }
        val confFile = File(dir, "best.conf")
        // warpscout skips its GitHub "latest version" call while this cache file is fresh
        File(dir, "warpscout-latest-version-${android.os.Process.myUid()}").writeText("0.19.0\n")
        cancelled = false
        app.gozarvpn.android.core.ChildCore.checkCpu()
        // fewer tunnels at once than on a PC (10): each one is a userspace network stack
        val pb = ProcessBuilder(bin.absolutePath, "scan", "-a", acct.absolutePath, "-p", "awg", "-P", "-jt", "4",
            "-stream-json", "-no-report", "-conf", confFile.absolutePath).directory(dir)
        pb.environment().apply {
            put("HOME", dir.absolutePath); put("TMPDIR", dir.absolutePath); put("NO_COLOR", "1")
            put("GOMEMLIMIT", "160MiB") // Go collects harder near this, instead of growing until Android kills the app
        }
        LogBuffer.add("[warpscan] اجرا: libwarpscout.so scan -p awg -jt 4")
        // left behind only if the whole app dies mid-scan; CrashLog reports it on the next start
        val marker = File(ctx.filesDir, CrashLog.SCAN_MARKER).apply { writeText(java.util.Date().toString()) }
        try {
            val p = pb.start()
            proc = p
            val stderr = ArrayDeque<String>()
            val errReader = Thread {
                runCatching {
                    p.errorStream.bufferedReader().forEachLine { line ->
                        val l = line.trim()
                        if (l.isEmpty() || Regex("^\\d+/\\d+$").matches(l)) return@forEachLine // per-endpoint counters
                        LogBuffer.add("[warpscan] ${l.take(300)}")
                        synchronized(stderr) { stderr.addLast(l); if (stderr.size > 50) stderr.removeFirst() }
                    }
                }
            }.also { it.isDaemon = true; it.start() }
            var result: JsonObject? = null
            var lastError: String? = null
            p.inputStream.bufferedReader().forEachLine { line ->
                val ev = runCatching { Json.parseToJsonElement(line).jsonObject }.getOrNull() ?: return@forEachLine
                when (ev.str("event")) {
                    "progress" -> onProgress(ev.str("phase") ?: "", ev.int("done"), ev.int("total"))
                    "endpoint" -> (ev["endpoint"] as? JsonObject)?.let { e -> if ((e["torn"] as? JsonPrimitive)?.booleanOrNull != true) onHit(hit(e)) }
                    "error" -> lastError = ev.str("error")?.also { LogBuffer.add("[warpscan] $it") }
                    "done" -> result = ev["result"] as? JsonObject
                }
            }
            val code = p.waitFor()
            errReader.join(500)
            LogBuffer.add("[warpscan] پایان، کد خروج $code" + if (code > 128) " (سیگنال ${code - 128}: سیستم پردازه را بست)" else "")
            if (cancelled) error("اسکن لغو شد.")
            val r = result ?: error(lastError ?: synchronized(stderr) { stderr.lastOrNull() }
                ?: "اسکنر WARP نتیجه‌ای برنگرداند (کد خروج $code).")
            return parse(r, confFile.takeIf { it.exists() }?.readText())
        } finally {
            proc = null
            marker.delete()
            dir.deleteRecursively() // holds the private key
        }
    }

    companion object {
        private fun JsonObject.str(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull
        private fun JsonObject.int(k: String) = (this[k] as? JsonPrimitive)?.intOrNull ?: 0
        private fun JsonObject.num(k: String) = (this[k] as? JsonPrimitive)?.doubleOrNull

        private fun hit(e: JsonObject) = Hit(
            e.str("endpoint") ?: "?", e.str("node"), e.str("node_city"),
            e.num("ping_ms"), e.num("tun_ping_ms"), e.num("loss_pct"),
        )

        // Go writes an empty list as null, so every array is read as "array or nothing"
        private fun JsonObject.list(k: String) = (this[k] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }

        /** The "done" event's result: working endpoints, lowest loss first, then lowest ping. */
        fun parse(r: JsonObject, conf: String?): Result {
            val working = r.list("working").map { hit(it) }
                .sortedWith(compareBy({ it.lossPct ?: 100.0 }, { it.tunPingMs ?: it.pingMs ?: 1e9 }))
            return Result(r.int("total"), working, r.list("torn").size, conf)
        }

        /** warpscout's account file from a stored sing-box WARP wireguard endpoint. */
        fun account(warpJson: String): JsonObject {
            val o = Json.parseToJsonElement(warpJson).jsonObject
            val addrs = o["address"]?.jsonArray.orEmpty().mapNotNull { it.jsonPrimitive.contentOrNull?.substringBefore('/') }
            val peer = o["peers"]?.jsonArray?.firstOrNull()?.jsonObject
            return buildJsonObject {
                put("id", ""); put("token", "")
                put("private_key", o.str("private_key") ?: error("کلید WARP پیدا نشد"))
                put("peer_public_key", peer?.str("public_key") ?: error("کلید peer WARP پیدا نشد"))
                addrs.firstOrNull { ':' !in it }?.let { put("ipv4", it) }
                addrs.firstOrNull { ':' in it }?.let { put("ipv6", it) }
            }
        }

        /** The saved address after [current] (wrapping round); the best one when [current] is not in the list. */
        fun next(hits: List<Hit>, current: String?): Hit? {
            val i = hits.indexOfFirst { it.endpoint == current }
            if (i < 0) return hits.firstOrNull()
            return hits[(i + 1) % hits.size].takeIf { it.endpoint != current }
        }

        /** The AmneziaWG config of the scan, pointed at [endpoint] ("ip:port"). */
        fun confFor(template: String, endpoint: String) =
            template.replace(Regex("(?m)^(\\s*Endpoint\\s*=\\s*).*$"), "$1$endpoint")
    }
}
