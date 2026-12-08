package app.gozarvpn.android.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.serialization.json.*

/** "What's new" after an update: the list for this version from assets/whatsnew.json (bundled, nothing downloaded). */
object WhatsNew {
    fun items(ctx: Context, version: String): List<String> = runCatching {
        val all = Json.parseToJsonElement(ctx.assets.open("whatsnew.json").bufferedReader().use { it.readText() }).jsonObject
        (all[version] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
    }.getOrDefault(emptyList())

    /** Shown only when an earlier version was used before: not on a fresh install, not twice. */
    fun shouldShow(lastSeen: String, installed: String, freshInstall: Boolean) =
        lastSeen != installed && !(lastSeen.isEmpty() && freshInstall)
}

@Composable
fun WhatsNewDialog(version: String, items: List<String>, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("تازه‌های نسخه‌ی ${ltr(version)}") },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (it in items) Row { Text("•  ", fontSize = 14.sp); Text(it, fontSize = 14.sp, lineHeight = 22.sp) }
            }
        },
        confirmButton = { Button(onClose) { Text("متوجه شدم") } },
    )
}
