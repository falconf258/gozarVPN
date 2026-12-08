package app.gozarvpn.android.data

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import java.io.File
import java.util.Date

/**
 * Why the app closed last time, for the log tab: our own uncaught-exception file plus Android's
 * exit record (crash, low memory, killed for CPU use...). Stays on the phone; the user copies it.
 */
object CrashLog {
    private const val CRASH_FILE = "last-crash.txt"
    const val SCAN_MARKER = "warpscan.running"

    fun install(ctx: Context) {
        val app = ctx.applicationContext
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching {
                File(app.filesDir, CRASH_FILE).writeText(
                    "${Date()} · thread ${t.name}\n${e.stackTraceToString().take(12000)}\n--- آخرین خط‌های لاگ ---\n" +
                        LogBuffer.lines.value.takeLast(200).joinToString("\n")
                )
            }
            prev?.uncaughtException(t, e)
        }
    }

    /** Moves what is known about the last close into the log. True when it was not a normal close. */
    fun report(ctx: Context): Boolean {
        var bad = false
        val crash = File(ctx.filesDir, CRASH_FILE)
        if (crash.exists()) {
            LogBuffer.add("[crash] برنامه دفعه‌ی قبل با خطا بسته شد:\n" + crash.readText())
            crash.delete(); bad = true
        }
        val marker = File(ctx.filesDir, SCAN_MARKER)
        if (marker.exists()) {
            LogBuffer.add("[warpscan] اسکن WARP دفعه‌ی قبل تمام نشد؛ برنامه وسط اسکن بسته شد (${marker.readText().trim()}).")
            marker.delete(); bad = true
        }
        if (Build.VERSION.SDK_INT >= 30) runCatching {
            val prefs = ctx.getSharedPreferences("crashlog", Context.MODE_PRIVATE)
            val am = ctx.getSystemService(ActivityManager::class.java)
            val last = am.getHistoricalProcessExitReasons(ctx.packageName, 0, 1).firstOrNull() ?: return@runCatching
            if (last.timestamp <= prefs.getLong("seen", 0)) return@runCatching
            prefs.edit().putLong("seen", last.timestamp).apply()
            val normal = last.reason in setOf(ApplicationExitInfo.REASON_EXIT_SELF, ApplicationExitInfo.REASON_USER_REQUESTED,
                ApplicationExitInfo.REASON_USER_STOPPED, ApplicationExitInfo.REASON_PACKAGE_UPDATED, ApplicationExitInfo.REASON_UNKNOWN)
            LogBuffer.add("[exit] بسته شدن قبلی برنامه: ${reasonName(last.reason)} · ${last.description ?: ""} · " +
                "pss=${last.pss / 1024}MB rss=${last.rss / 1024}MB · ${Date(last.timestamp)}")
            if (!normal) bad = true
        }
        return bad
    }

    private fun reasonName(r: Int) = when (r) {
        ApplicationExitInfo.REASON_CRASH -> "crash (خطای برنامه)"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "native crash"
        ApplicationExitInfo.REASON_ANR -> "ANR (هنگ)"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "low memory (کمبود حافظه)"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "excessive resource use (مصرف زیاد CPU)"
        ApplicationExitInfo.REASON_SIGNALED -> "signaled (کشته شد توسط سیستم)"
        ApplicationExitInfo.REASON_OTHER -> "other (سیستم)"
        ApplicationExitInfo.REASON_EXIT_SELF -> "exit self"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "user requested"
        ApplicationExitInfo.REASON_USER_STOPPED -> "user stopped"
        ApplicationExitInfo.REASON_PACKAGE_UPDATED -> "package updated"
        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "dependency died"
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "initialization failure"
        ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "permission change"
        else -> "reason $r"
    }
}
