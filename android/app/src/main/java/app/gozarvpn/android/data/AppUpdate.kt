package app.gozarvpn.android.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URL
import java.security.MessageDigest

/**
 * Updates of the app itself from the project's GitHub Releases (public API, no token: it works
 * once the repository or its releases are public; a private repo answers 404). The APK is picked by
 * this phone's CPU type, its version is read from the file name (release tags follow the Windows
 * version), and it must match SHA256SUMS.txt from the same release before it is offered to install.
 */
object AppUpdate {
    const val OWNER = "falconf258"
    const val REPO = "gozarVPN"
    const val RELEASES_PAGE = "https://github.com/$OWNER/$REPO/releases"
    // the newest few releases are enough and keep each check small
    private const val API = "https://api.github.com/repos/$OWNER/$REPO/releases?per_page=5"

    data class Found(
        val version: String, val tag: String, val title: String, val notes: String, val prerelease: Boolean,
        val file: String, val url: String, val size: Long, val sumsUrl: String?,
    )

    /**
     * Asked on every app open; only a reopen within this time reuses the last answer (so quick app
     * switching does not ask again). A manual check always asks.
     */
    const val CHECK_EVERY_MS = 30 * 60_000L

    fun needsCheck(lastCheck: Long, now: Long) = now - lastCheck >= CHECK_EVERY_MS || now < lastCheck

    /** A newer version than the installed one is known (badge on the More tab). */
    fun hasNewer(latest: String, installed: String) = latest.isNotEmpty() && cmp(latest, installed) > 0

    /** Offer it in a dialog, unless the user chose "don't show again" for exactly this version. */
    fun shouldPrompt(latest: String, installed: String, skipped: String) = hasNewer(latest, installed) && latest != skipped

    /** Post the notice only for a version newer than the app, not skipped and not already announced. */
    fun shouldNotify(latest: String, installed: String, skipped: String, notified: String) =
        shouldPrompt(latest, installed, skipped) && latest != notified

    private const val CHANNEL = "updates"
    private const val NOTICE_ID = 7101
    const val EXTRA_OPEN_UPDATE = "open_update"
    /** Set when the notice is tapped: the app opens on More, where the update row is. */
    val openUpdate = kotlinx.coroutines.flow.MutableStateFlow(false)

    /** Status-bar notice "a new version is out", once per version; silently skipped without the permission. */
    fun notifyNew(ctx: Context, version: String) {
        val repo = Repo.get(ctx)
        val s = repo.state.value.settings
        val installed = runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "0"
        if (!s.updateNotify || !shouldNotify(version, installed, s.updateSkip, s.updateNotified)) return
        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = ctx.getSystemService(android.app.NotificationManager::class.java)
        nm.createNotificationChannel(android.app.NotificationChannel(CHANNEL, "نسخه‌ی جدید برنامه", android.app.NotificationManager.IMPORTANCE_DEFAULT))
        val open = android.app.PendingIntent.getActivity(
            ctx, 7101,
            Intent(ctx, app.gozarvpn.android.MainActivity::class.java).putExtra(EXTRA_OPEN_UPDATE, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
        )
        nm.notify(NOTICE_ID, android.app.Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("نسخه‌ی جدید GozarVpn آمد: $version")
            .setContentText("برای دانلود و نصب بزنید")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build())
        repo.updateSettings { it.copy(updateNotified = version) }
    }

    /** The notice goes away once the version is installed or skipped. */
    fun clearNotice(ctx: Context) = runCatching { ctx.getSystemService(android.app.NotificationManager::class.java).cancel(NOTICE_ID) }

    /** Shared between the launch check, the dialog and the update card. */
    val found = kotlinx.coroutines.flow.MutableStateFlow<Found?>(null)
    /** Set by the dialog's "update" button: the update card then downloads and installs. */
    val startDownload = kotlinx.coroutines.flow.MutableStateFlow(false)

    fun cmp(a: String, b: String): Int {
        val pa = a.split('.').map { it.toIntOrNull() ?: 0 }
        val pb = b.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val d = pa.getOrElse(i) { 0 } - pb.getOrElse(i) { 0 }
            if (d != 0) return d.coerceIn(-1, 1)
        }
        return 0
    }

    /** Newest APK above [current] for the first matching ABI in [abis] (universal as the fallback). */
    fun pick(releasesJson: String, current: String, abis: List<String>, beta: Boolean): Found? {
        val wanted = abis.filter { it == "arm64-v8a" || it == "armeabi-v7a" } + "universal"
        val re = Regex("^GozarVpn-(\\d+\\.\\d+\\.\\d+)-([a-z0-9-]+?)-release\\.apk$")
        var best: Pair<Found, Int>? = null
        for (r in Json.parseToJsonElement(releasesJson).jsonArray.map { it.jsonObject }) {
            if (r["draft"]?.jsonPrimitive?.booleanOrNull == true) continue
            val pre = r["prerelease"]?.jsonPrimitive?.booleanOrNull == true
            if (pre && !beta) continue
            val assets = (r["assets"] as? JsonArray)?.map { it.jsonObject } ?: continue
            val sums = assets.firstOrNull { it["name"]?.jsonPrimitive?.contentOrNull == "SHA256SUMS.txt" }?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
            for (a in assets) {
                val name = a["name"]?.jsonPrimitive?.contentOrNull ?: continue
                val m = re.find(name) ?: continue
                val (ver, abi) = m.destructured
                val rank = wanted.indexOf(abi)
                if (rank < 0 || cmp(ver, current) <= 0) continue
                val f = Found(
                    ver, r["tag_name"]?.jsonPrimitive?.contentOrNull ?: "", r["name"]?.jsonPrimitive?.contentOrNull ?: "",
                    r["body"]?.jsonPrimitive?.contentOrNull ?: "", pre, name,
                    a["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: continue, a["size"]?.jsonPrimitive?.longOrNull ?: 0, sums,
                )
                val b = best
                if (b == null || cmp(ver, b.first.version) > 0 || (cmp(ver, b.first.version) == 0 && rank < b.second)) best = f to rank
            }
        }
        return best?.first
    }

    fun hashFromSums(text: String, file: String): String? = text.lines().firstNotNullOfOrNull { line ->
        Regex("^([0-9a-fA-F]{64})\\s+\\*?(.+)$").find(line.trim())?.takeIf { it.groupValues[2].trim() == file }?.groupValues?.get(1)?.lowercase()
    }

    /** User-facing text for a failed request. */
    fun friendly(t: Throwable): String {
        val m = t.message ?: t.javaClass.simpleName
        return when {
            "HTTP 404" in m -> "نسخه‌ای روی GitHub پیدا نشد: مخزن هنوز خصوصی است یا منتشر نشده."
            "HTTP 403" in m -> "GitHub موقتاً اجازه نداد (محدودیت تعداد درخواست)؛ کمی بعد دوباره امتحان کنید."
            t is java.net.SocketTimeoutException || t is java.net.UnknownHostException || t is java.net.ConnectException || t is javax.net.ssl.SSLException ->
                "GitHub جواب نداد (احتمالاً فیلتر یا اینترنت ضعیف). اگر وصل نیستید، به VPN وصل شوید و دوباره امتحان کنید؛ برنامه از همان اتصال استفاده می‌کند."
            else -> m
        }
    }

    /** Direct, then through the engine's SOCKS port if one is up (our app is outside the TUN then). */
    private fun paths(socksPort: Int?) = listOfNotNull(Proxy.NO_PROXY, socksPort?.let { Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", it)) })

    /** Each path in turn, [rounds] times over, with a short pause between tries (a bad link often recovers in seconds). */
    private fun <T> anyPath(socksPort: Int?, rounds: Int = 2, fn: (Proxy) -> T): T {
        var first: Throwable? = null
        repeat(rounds) { round ->
            for (p in paths(socksPort)) {
                try { return fn(p) } catch (t: Throwable) { if (first == null) first = t }
            }
            if (round < rounds - 1) Thread.sleep(2000)
        }
        throw first!!
    }

    private fun open(url: String, proxy: Proxy, from: Long = 0): HttpURLConnection {
        val c = URL(url).openConnection(proxy) as HttpURLConnection
        c.connectTimeout = 15000; c.readTimeout = 30000
        c.setRequestProperty("User-Agent", "gozarvpn-updater")
        c.setRequestProperty("Accept", "application/vnd.github+json")
        if (from > 0) c.setRequestProperty("Range", "bytes=$from-")
        val code = c.responseCode
        if (code != 200 && !(from > 0 && (code == 206 || code == 416))) { c.disconnect(); error("HTTP $code") }
        return c
    }

    private fun text(url: String, proxy: Proxy) = open(url, proxy).let { c -> try { c.inputStream.bufferedReader().readText() } finally { c.disconnect() } }

    /** On github.com itself, not api.github.com: no per-IP limit (shared Iranian IPs hit the API's 60/hour). */
    private const val LATEST = "https://github.com/$OWNER/$REPO/releases/latest/download"
    const val LATEST_SUMS = "$LATEST/SHA256SUMS.txt"

    /** The fallback check: the newest release's SHA256SUMS.txt names every APK with its version. */
    fun pickFromSums(sums: String, current: String, abis: List<String>): Found? {
        val wanted = abis.filter { it == "arm64-v8a" || it == "armeabi-v7a" } + "universal"
        val re = Regex("^[0-9a-fA-F]{64}\\s+\\*?(GozarVpn-(\\d+\\.\\d+\\.\\d+)-([a-z0-9-]+?)-release\\.apk)$")
        return sums.lines().mapNotNull { re.find(it.trim())?.destructured }
            .filter { (_, ver, abi) -> abi in wanted && cmp(ver, current) > 0 }
            .minByOrNull { (_, _, abi) -> wanted.indexOf(abi) }
            ?.let { (name, ver, _) -> Found(ver, "", "", "", false, name, "$LATEST/$name", 0, LATEST_SUMS) }
    }

    fun check(ctx: Context, socksPort: Int?, beta: Boolean): Found? {
        val current = runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "0"
        val abis = Build.SUPPORTED_ABIS.toList()
        return try {
            pick(anyPath(socksPort) { text(API, it) }, current, abis, beta)
        } catch (api: Throwable) {
            try { pickFromSums(anyPath(socksPort) { text(LATEST_SUMS, it) }, current, abis) } catch (_: Throwable) { throw api }
        }
    }

    private fun sha256(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { i -> val b = ByteArray(64 * 1024); while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** One try: continues [part] from where it stopped (Range), or starts over if the server ignores that. */
    internal fun fetchInto(url: String, part: File, proxy: Proxy, size: Long, progress: (Float) -> Unit, cancelled: () -> Boolean) {
        val from = part.length()
        val c = open(url, proxy, from)
        try {
            if (c.responseCode == 416) return // nothing left to fetch; the hash decides
            val append = c.responseCode == 206
            val total = (if (append) from else 0) + (c.contentLengthLong.takeIf { it > 0 } ?: (size - (if (append) from else 0)))
            var done = if (append) from else 0L
            c.inputStream.use { input ->
                java.io.FileOutputStream(part, append).use { o ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        if (cancelled()) error(CANCELLED)
                        val n = input.read(buf)
                        if (n < 0) break
                        o.write(buf, 0, n)
                        done += n
                        if (total > 0) progress(done.toFloat() / total)
                    }
                }
            }
            if (total > 0 && done < total) error("اتصال وسط دانلود قطع شد ($done از $total بایت)")
        } finally { c.disconnect() }
    }

    const val CANCELLED = "لغو شد"
    private const val TRIES = 8

    /**
     * Downloads [f] into the cache, checks SHA-256 and that it is signed with the same key as the
     * installed app. A broken connection is retried ([TRIES] times, direct and through the engine in
     * turn) and the download continues where it stopped, also on the next "download" press.
     * [progress] gets 0..1; [note] gets retry messages; [cancelled] stops it. Returns the verified file.
     */
    fun download(ctx: Context, f: Found, socksPort: () -> Int?, progress: (Float) -> Unit, note: (String) -> Unit, cancelled: () -> Boolean): File {
        val sumsUrl = f.sumsUrl ?: error("این نسخه فایل SHA256SUMS.txt ندارد؛ برای امنیت دانلود نمی‌شود. از صفحه‌ی انتشارها دستی بگیرید.")
        val want = hashFromSums(anyPath(socksPort(), rounds = 3) { text(sumsUrl, it) }, f.file) ?: error("هش ${f.file} در SHA256SUMS.txt نیست")
        val dir = File(ctx.cacheDir, "update").apply { mkdirs() }
        // keep only this version's file and its unfinished part
        dir.listFiles()?.forEach { if (it.name != f.file && it.name != "${f.file}.part") it.deleteRecursively() }
        val out = File(dir, f.file)
        val part = File(dir, "${f.file}.part")
        if (out.exists() && sha256(out) == want && sameSigner(ctx, out)) return out
        out.delete()
        var last: Throwable? = null
        for (attempt in 0 until TRIES) {
            if (cancelled()) error(CANCELLED)
            val ways = paths(socksPort())
            try {
                fetchInto(f.url, part, ways[attempt % ways.size], f.size, progress, cancelled)
                last = null; break
            } catch (t: Throwable) {
                if (cancelled() || t is kotlinx.coroutines.CancellationException) throw t
                last = t
                if (attempt < TRIES - 1) {
                    note("اتصال قطع شد؛ ادامه‌ی دانلود از همان‌جا (تلاش ${attempt + 2} از $TRIES)…")
                    Thread.sleep(minOf(3000L * (attempt + 1), 15000L))
                }
            }
        }
        last?.let { throw IllegalStateException("دانلود بعد از $TRIES تلاش تمام نشد (${it.message}). دوباره «دانلود» را بزنید؛ از همان‌جا ادامه می‌دهد.", it) }
        if (sha256(part) != want) { part.delete(); error("هش فایل دانلودشده درست نیست؛ فایل حذف شد. دوباره «دانلود» را بزنید.") }
        part.renameTo(out)
        if (!sameSigner(ctx, out)) { out.delete(); error("این فایل با کلید دیگری امضا شده و روی این نسخه نصب نمی‌شود. اگر نسخه‌ی فعلی را از جای دیگری (نسخه‌ی آزمایشی/دیباگ) نصب کرده‌اید، اول آن را حذف کنید و نسخه‌ی جدید را دستی نصب کنید.") }
        return out
    }

    /** What the update card shows; kept here so the work outlives the screen (switching tabs no longer stops it). */
    data class Ui(val status: String? = null, val progress: Float? = null, val apk: File? = null, val busy: Boolean = false)
    val ui = kotlinx.coroutines.flow.MutableStateFlow(Ui())
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
    @Volatile private var cancel = false

    fun cancelDownload() { cancel = true }

    /** Check (unless [f] is known), then optionally download; one at a time, in the app's own scope. */
    fun start(ctx: Context, socksPort: () -> Int?, beta: Boolean, known: Found?, thenDownload: Boolean) {
        if (ui.value.busy) return
        val app = ctx.applicationContext
        ui.value = Ui(status = if (known == null) "در حال بررسی…" else null, busy = true)
        cancel = false
        scope.launch {
            var f = known
            if (f == null) {
                val r = runCatching { check(app, socksPort(), beta) }
                r.onSuccess { found.value = it; Repo.get(app).updateSettings { s -> s.copy(updateLatest = it?.version ?: "", updateLastCheck = System.currentTimeMillis()) } }
                f = r.getOrNull()
                ui.value = Ui(status = r.fold(
                    { if (it == null) "شما از آخرین نسخه استفاده می‌کنید." else "نسخه‌ی جدید: ${it.version}${if (it.prerelease) " (آزمایشی)" else ""}${if (it.size > 0) " · ${"%.1f".format(it.size / 1048576.0)} MB" else ""}" },
                    { "خطا: ${friendly(it)}" },
                ), busy = thenDownload && f != null)
            }
            if (!thenDownload || f == null) { ui.value = ui.value.copy(busy = false); return@launch }
            ui.value = Ui(status = "در حال دانلود ${f.file}…", progress = 0f, busy = true)
            val r = runCatching {
                download(app, f, socksPort, { p -> ui.value = ui.value.copy(progress = p) }, { n -> ui.value = ui.value.copy(status = n) }, { cancel })
            }
            ui.value = r.fold(
                { Ui(status = "دانلود و بررسی هش انجام شد. «نصب» را بزنید.", apk = it) },
                { Ui(status = if (cancel) "دانلود لغو شد. با «دانلود» از همان‌جا ادامه می‌دهد." else "خطا: ${friendly(it)}") },
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun signers(pm: PackageManager, info: android.content.pm.PackageInfo?): Set<String> {
        val sigs = if (Build.VERSION.SDK_INT >= 28) info?.signingInfo?.apkContentsSigners else info?.signatures
        return sigs.orEmpty().map { s -> MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) } }.toSet()
    }

    @Suppress("DEPRECATION")
    private fun sameSigner(ctx: Context, apk: File): Boolean {
        val pm = ctx.packageManager
        val flag = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val mine = signers(pm, pm.getPackageInfo(ctx.packageName, flag))
        val theirs = signers(pm, pm.getPackageArchiveInfo(apk.absolutePath, flag))
        // if Android cannot read the archive's signers here, leave the decision to the installer
        return theirs.isEmpty() || mine.intersect(theirs).isNotEmpty()
    }

    /** True when this app may open the installer; otherwise the caller sends the user to [allowInstallSettings]. */
    fun canInstall(ctx: Context) = ctx.packageManager.canRequestPackageInstalls()

    fun allowInstallSettings(ctx: Context) = Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))

    fun installIntent(ctx: Context, apk: File): Intent {
        val uri = androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.update", apk)
        return Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
