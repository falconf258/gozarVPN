package app.gozarvpn.android.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gozarvpn.android.data.AppState
import app.gozarvpn.android.core.ProxyCores
import app.gozarvpn.android.data.AppUpdate
import app.gozarvpn.android.vpn.GozarVpnService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** "Update the app" card: check GitHub Releases, download with progress (cancellable), verify, install. */
@Composable
fun UpdateCard(vm: AppViewModel, app: AppState) {
    val ctx = LocalContext.current
    val s = app.settings
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "-" }
    // the check and download run in AppUpdate's own scope: leaving this screen does not stop them
    val ui by AppUpdate.ui.collectAsState()
    val status = ui.status
    val progress = ui.progress
    val apk = ui.apk
    // what the launch check already found shows up here without asking GitHub again
    val found by AppUpdate.found.collectAsState()
    // direct, else the running engine's SOCKS port (also Aether/Tor/Clash, whose port the service does not report)
    val socks = { GozarVpnService.state.value.socksPort ?: ProxyCores.socksPortFor(vm.state.value.settings.engine) }
    val start = { known: AppUpdate.Found?, dl: Boolean -> AppUpdate.start(ctx, socks, s.updateBeta, known, dl) }

    // "update" in the launch dialog or the row at the top of More: straight to the download
    val startDl by AppUpdate.startDownload.collectAsState()
    androidx.compose.runtime.LaunchedEffect(startDl) {
        if (!startDl) return@LaunchedEffect
        AppUpdate.startDownload.value = false
        start(found, true)
    }

    GCard {
        H("به‌روزرسانی برنامه")
        Hint("نسخه‌ی فعلی: $version · از GitHub (اگر مستقیم باز نشد، از طریق اتصال فعلی VPN). فایل با SHA256SUMS.txt همان نسخه بررسی می‌شود.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ start(null, false) }, enabled = !ui.busy) { Text("بررسی به‌روزرسانی") }
            OutlinedButton({ ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppUpdate.RELEASES_PAGE)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }) { Text("صفحه‌ی انتشارها") }
        }
        status?.let { Text(it, fontSize = 13.sp) }
        found?.let { f ->
            if (f.notes.isNotBlank()) Text(
                f.notes.replace(Regex("[*#`>]+"), "").trim(), color = Muted, fontSize = 12.sp, lineHeight = 18.sp,
                modifier = Modifier.heightIn(max = 160.dp).verticalScroll(rememberScrollState()),
            )
            val p = progress
            when {
                p != null -> {
                    LinearProgressIndicator(progress = { fraction(p, 1f) }, modifier = Modifier.fillMaxWidth())
                    TextButton({ AppUpdate.cancelDownload() }) { Text("لغو دانلود") }
                }
                ui.busy -> {}
                apk == null -> Button({ start(f, true) }) { Text("دانلود ${f.version}") }
                else -> Button({
                    if (!AppUpdate.canInstall(ctx)) {
                        AppUpdate.ui.value = ui.copy(status = "اجازه‌ی «نصب برنامه‌های ناشناس» را برای GozarVpn بدهید و برگردید، بعد دوباره «نصب» را بزنید.")
                        ctx.startActivity(AppUpdate.allowInstallSettings(ctx).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } else ctx.startActivity(AppUpdate.installIntent(ctx, apk!!))
                }) { Text("نصب") }
            }
        }
        SettingSwitch("بررسی خودکار هنگام باز شدن برنامه", "هر بار که برنامه باز می‌شود آخرین نسخه را از GitHub می‌پرسد و اگر نسخه‌ی جدیدی باشد خبر می‌دهد", s.autoUpdateCheck) { v -> vm.repo.updateSettings { it.copy(autoUpdateCheck = v) } }
        // Android 13+: the notice needs the notifications permission; asked only when this is turned on
        val askNotify = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
        SettingSwitch("اعلان نسخه‌ی جدید", "وقتی موقع باز شدن برنامه نسخه‌ی جدیدی پیدا شود، یک بار هم در نوار اعلان‌های گوشی خبر می‌دهد", s.updateNotify) { v ->
            vm.repo.updateSettings { it.copy(updateNotify = v) }
            if (!v) AppUpdate.clearNotice(ctx)
            else if (android.os.Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) askNotify.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        SettingSwitch("نسخه‌های آزمایشی", "نسخه‌های pre-release هم پیشنهاد شوند", s.updateBeta) { v -> vm.repo.updateSettings { it.copy(updateBeta = v) } }
    }
}
