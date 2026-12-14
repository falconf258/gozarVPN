package app.gozarvpn.android.ui

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.gozarvpn.android.data.Settings
import app.gozarvpn.android.data.Tester
import app.gozarvpn.android.vpn.VpnStatus

/**
 * Land of the world as 3-degree cells (lon -180..180, lat 78..-54), one hex string per row.
 * Made from Natural Earth's 1:110m land polygons, which are in the public domain.
 */
object WorldMap {
    const val STEP = 3f
    const val LON0 = -180f
    const val LAT0 = 78f
    const val COLS = 120
    private val ROWS = arrayOf(
        "0000192fc7fff80000002003800000",
        "000018bec07ff800000201fff41000",
        "03c003cbf83fe0000c0037ffffff80",
        "87ffffffae3f80007fcff7ffffffff",
        "03ffffffbc1c0600effffffffffffe",
        "07fffff8300c0003dfffffffffff5c",
        "0083fff83a000022cfffffffffe040",
        "0000fffe3f0000209fffffffff80c0",
        "00007fffbf80005ffffffffffff080",
        "00001ffffc00001ffffffffffff000",
        "00001ffffc00001ffd7fffffffd000",
        "00001ffff800005df87fffffff9000",
        "00001fffe000007073fffffff60000",
        "00001fffe000007097fffffffa2000",
        "00000fffc000003e00fffffff0c000",
        "000007ff8000007f98fffffff90000",
        "000001f0800000fffef7fffff80000",
        "000000f0000001fffff8fffff00000",
        "00000060400001ffff7f1fdfc00000",
        "00000072080001ffff3e0f1e800000",
        "0000001e000003ffffbc0e1f080000",
        "00000003000003fffff00607000000",
        "000000011d0001fffff80601000000",
        "000000003f0000fffff80000040000",
        "000000003fe00043fff00008300000",
        "000000003fe00001ffe00006e00000",
        "000000007ff80001ffc00002688000",
        "000000007ffe0000ff800002007000",
        "000000007fff0000ff800000c03800",
        "000000003fff0000ff800000000000",
        "000000001ffe0000ffc80000019000",
        "000000000ffe0000ff98000007d800",
        "0000000007fe0000ff1000000ff800",
        "0000000007fc00007f3000003ffc00",
        "000000000ff000007e0000003ffe00",
        "000000000ff000007e0000003ffe00",
        "000000000fe000003c0000001ffe00",
        "000000000fc0000020000000103c00",
        "000000001f80000000000000001c02",
        "000000001e00000000000000000002",
        "000000000c00000000000000000004",
        "000000001c00000000000000000008",
        "000000001800000000000000000000",
        "000000001800000000000000000000"
    )
    val rows get() = ROWS.size
    fun land(r: Int, c: Int): Boolean {
        val h = ROWS[r]; val i = c / 4
        return (Character.digit(h[i], 16) shr (3 - c % 4)) and 1 == 1
    }
}

/** Where a country is drawn on the map (lon, lat): capital or main data-centre city. */
val COUNTRY_POS = mapOf(
    "IR" to (51.4f to 35.7f), "DE" to (8.7f to 50.1f), "NL" to (4.9f to 52.4f), "GB" to (-0.1f to 51.5f), "FR" to (2.35f to 48.85f),
    "US" to (-77f to 39f), "CA" to (-79.4f to 43.7f), "SE" to (18f to 59.3f), "FI" to (24.9f to 60.2f), "AT" to (16.4f to 48.2f),
    "CH" to (8.5f to 47.4f), "SG" to (103.8f to 1.35f), "JP" to (139.7f to 35.7f), "TR" to (29f to 41f), "AE" to (55.3f to 25.2f),
    "IT" to (9.2f to 45.5f), "ES" to (-3.7f to 40.4f), "PL" to (21f to 52.2f), "RO" to (26.1f to 44.4f), "RU" to (37.6f to 55.75f),
    "IN" to (72.9f to 19.1f), "HK" to (114.2f to 22.3f), "AU" to (151.2f to -33.9f), "BR" to (-46.6f to -23.5f), "NO" to (10.75f to 59.9f),
    "DK" to (12.6f to 55.7f), "BE" to (4.35f to 50.85f), "CZ" to (14.4f to 50.1f), "BG" to (23.3f to 42.7f), "AM" to (44.5f to 40.2f),
    "GE" to (44.8f to 41.7f), "AZ" to (49.9f to 40.4f), "QA" to (51.5f to 25.3f), "IL" to (34.8f to 32.1f), "KR" to (127f to 37.5f),
)
val COUNTRY_FA = mapOf(
    "IR" to "تهران", "DE" to "آلمان", "NL" to "هلند", "GB" to "انگلیس", "FR" to "فرانسه", "US" to "آمریکا", "CA" to "کانادا",
    "SE" to "سوئد", "FI" to "فنلاند", "AT" to "اتریش", "CH" to "سوئیس", "SG" to "سنگاپور", "JP" to "ژاپن", "TR" to "ترکیه",
    "AE" to "امارات", "IT" to "ایتالیا", "ES" to "اسپانیا", "PL" to "لهستان", "RO" to "رومانی", "RU" to "روسیه", "IN" to "هند",
    "HK" to "هنگ‌کنگ", "AU" to "استرالیا", "BR" to "برزیل", "NO" to "نروژ", "DK" to "دانمارک", "BE" to "بلژیک", "CZ" to "چک",
    "BG" to "بلغارستان", "AM" to "ارمنستان", "GE" to "گرجستان", "AZ" to "آذربایجان", "QA" to "قطر", "IL" to "اسرائیل", "KR" to "کره‌ی جنوبی",
)
/** Country names for the map labels (COUNTRY_FA says Tehran for Iran, the start point). */
val COUNTRY_FA_NAME = COUNTRY_FA + ("IR" to "ایران")
/** Cloudflare data-centre codes (the trace's colo) for the usual WARP exits from Iran. */
private val COLO_CC = mapOf(
    "FRA" to "DE", "DUS" to "DE", "HAM" to "DE", "MUC" to "DE", "TXL" to "DE", "BER" to "DE", "AMS" to "NL", "LHR" to "GB", "MAN" to "GB",
    "CDG" to "FR", "MRS" to "FR", "ARN" to "SE", "HEL" to "FI", "VIE" to "AT", "ZRH" to "CH", "GVA" to "CH", "IST" to "TR", "DXB" to "AE",
    "FRU" to "TR", "MXP" to "IT", "FCO" to "IT", "MAD" to "ES", "WAW" to "PL", "OTP" to "RO", "SIN" to "SG", "NRT" to "JP", "HKG" to "HK",
    "EVN" to "AM", "TBS" to "GE", "GYD" to "AZ", "DOH" to "QA", "TLV" to "IL", "SOF" to "BG", "PRG" to "CZ", "CPH" to "DK", "OSL" to "NO", "BRU" to "BE",
)

/** Where traffic leaves, and how we know: the real exit check first, then what the settings ask for. */
fun routeTarget(s: Settings, exit: Tester.ExitInfo?, connected: Boolean): Pair<String?, String> {
    if (connected && exit != null) {
        exit.flagCode()?.takeIf { it in COUNTRY_POS && it != "IR" }?.let { return it to "از بررسی آی‌پی خروجی" }
        COLO_CC[exit.colo.uppercase()]?.let { return it to "دیتاسنتر کلودفلر ${exit.colo}" }
    }
    val asked = when (s.engine) {
        "aether" -> when {
            s.aetherHandshakeVia.isNotBlank() && !s.aetherH2 -> s.aetherHandshakeVia
            s.aetherProtocol == "gool" && s.aetherNat64.length == 2 -> s.aetherNat64
            else -> ""
        }
        "psiphon" -> s.psiphonRegion
        "tor" -> s.torExitCountry
        else -> ""
    }.uppercase()
    if (asked in COUNTRY_POS) return asked to "طبق تنظیمات"
    return null to (if (connected) "کشور خروجی معلوم نیست" else "بعد از اتصال معلوم می‌شود")
}

private fun statusText(status: VpnStatus) = when (status) {
    VpnStatus.Connected -> "متصل"; VpnStatus.Starting -> "در حال اتصال"; VpnStatus.Error -> "خطا"; VpnStatus.Stopped -> "قطع"; VpnStatus.Paused -> "متوقف موقت"
}

/** Dark Halo: a thick ring in the theme colour with a soft glow, around a dark round button. */
@Composable
fun HaloOrb(status: VpnStatus, stateColor: Color, clock: Long, onToggle: () -> Unit) {
    val p = LocalPalette.current
    val spin = (clock % 1400L) / 1400f * 360f
    val wave = 0.5f - 0.5f * kotlin.math.cos(2.0 * Math.PI * ((clock % 3000L) / 3000f)).toFloat()
    val ring = when (status) { VpnStatus.Connected -> p.accent; VpnStatus.Starting -> Warn; VpnStatus.Error -> Bad; else -> p.muted.copy(alpha = 0.55f) }
    Box(Modifier.size(248.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r0 = size.minDimension / 2
            drawCircle(Brush.radialGradient(listOf(ring.copy(alpha = if (status == VpnStatus.Connected) 0.30f + 0.08f * wave else 0.14f), Color.Transparent), center, r0))
            drawCircle(p.accent.copy(alpha = 0.22f), r0 - 4.dp.toPx(), style = Stroke(2.dp.toPx()))
            val inset = 24.dp.toPx()
            if (status == VpnStatus.Starting) {
                drawCircle(Warn.copy(alpha = 0.15f), r0 - inset, style = Stroke(6.dp.toPx()))
                rotate(spin) { drawArc(Warn, 0f, 120f, false, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round)) }
            } else drawCircle(ring, r0 - inset, style = Stroke(6.dp.toPx()))
        }
        Column(
            Modifier.size(150.dp).clip(CircleShape).background(Color(0xFF13263B)).border(1.dp, p.accent.copy(alpha = 0.25f), CircleShape)
                .clickable(onClick = onToggle).semantics { contentDescription = "اتصال" },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.PowerSettingsNew, null, tint = ring.copy(alpha = 1f), modifier = Modifier.size(46.dp))
            Text(statusText(status), color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

/** Liquid Glass: a frosted round button with a light rim over the colour blobs. */
@Composable
fun GlassOrb(status: VpnStatus, stateColor: Color, clock: Long, onToggle: () -> Unit) {
    val p = LocalPalette.current
    val spin = (clock % 1400L) / 1400f * 360f
    Box(Modifier.size(244.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r0 = size.minDimension / 2
            when (status) {
                VpnStatus.Starting -> rotate(spin) { drawArc(Brush.sweepGradient(listOf(Color.Transparent, Warn, Color.Transparent)), 0f, 200f, false, Offset(4.dp.toPx(), 4.dp.toPx()), Size(size.width - 8.dp.toPx(), size.height - 8.dp.toPx()), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round)) }
                VpnStatus.Connected -> drawCircle(Good.copy(alpha = 0.75f), r0 - 4.dp.toPx(), style = Stroke(3.dp.toPx()))
                else -> drawCircle(Color.White.copy(alpha = 0.18f), r0 - 4.dp.toPx(), style = Stroke(1.5.dp.toPx()))
            }
        }
        Column(
            Modifier.size(214.dp).clip(CircleShape).background(Color(0x7A1A1F45))
                .border(BorderStroke(1.dp, Brush.verticalGradient(listOf(Color(0xB3FFFFFF), Color(0x26FFFFFF)))), CircleShape)
                .clickable(onClick = onToggle).semantics { contentDescription = "اتصال" },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.PowerSettingsNew, null, tint = Color.White, modifier = Modifier.size(50.dp))
            Spacer(Modifier.height(6.dp))
            Text(statusText(status), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}

/** Map & Route: an offline dot map with the line from Tehran to the exit, and a wide connect button. */
@Composable
fun RouteHero(status: VpnStatus, stateColor: Color, s: Settings, exit: Tester.ExitInfo?, clock: Long, onToggle: () -> Unit) {
    val p = LocalPalette.current
    val connected = status == VpnStatus.Connected
    val (cc, how) = routeTarget(s, exit, connected)
    val from = COUNTRY_POS.getValue("IR")
    val to = cc?.let { COUNTRY_POS[it] }
    // Europe / Asia by default; widen to the Americas or the south when the exit is there
    val lonMin = if (to != null && to.first < -20f) -130f else -15f
    val lonMax = if (to != null && to.first > 120f) 160f else 125f
    val latMax = 72f
    val latMin = if (to != null && to.second < 0f) -45f else -5f
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val labelStyle = androidx.compose.ui.text.TextStyle(color = p.text, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(22.dp)).background(p.card)
                .border(1.dp, p.cardBorder, RoundedCornerShape(22.dp)),
        ) {
            Canvas(Modifier.fillMaxSize().padding(10.dp).semantics { contentDescription = "نقشه‌ی مسیر از تهران تا ${cc?.let { COUNTRY_FA[it] } ?: "خروجی"}" }) {
                fun xy(lon: Float, lat: Float) = Offset((lon - lonMin) / (lonMax - lonMin) * size.width, (latMax - lat) / (latMax - latMin) * size.height)
                val dot = 1.5.dp.toPx(); val land = Color(0xFF2B5049)
                for (r in 0 until WorldMap.rows) {
                    val lat = WorldMap.LAT0 - r * WorldMap.STEP - WorldMap.STEP / 2
                    if (lat > latMax || lat < latMin) continue
                    for (c in 0 until WorldMap.COLS) {
                        val lon = WorldMap.LON0 + c * WorldMap.STEP + WorldMap.STEP / 2
                        if (lon < lonMin || lon > lonMax || !WorldMap.land(r, c)) continue
                        drawCircle(land, dot, xy(lon, lat))
                    }
                }
                val a = xy(from.first, from.second)
                if (to != null) {
                    val b = xy(to.first, to.second)
                    val lift = (kotlin.math.abs(b.x - a.x) * 0.35f).coerceAtLeast(30.dp.toPx())
                    val path = Path().apply { moveTo(a.x, a.y); quadraticTo((a.x + b.x) / 2, minOf(a.y, b.y) - lift, b.x, b.y) }
                    val phase = if (connected) -(clock % 1000L) / 1000f * 20.dp.toPx() else 0f
                    drawPath(path, if (connected) p.accent else p.muted, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 7.dp.toPx()), phase)))
                    drawCircle(p.accent.copy(alpha = 0.25f), 14.dp.toPx(), b)
                    drawCircle(p.accent, 6.dp.toPx(), b)
                }
                val pulse = ((clock % 1600L) / 1600f)
                if (status == VpnStatus.Starting) drawCircle(Warn.copy(alpha = 0.6f * (1 - pulse)), 6.dp.toPx() + 16.dp.toPx() * pulse, a)
                drawCircle(Color(0xFFEAF5F2), 5.dp.toPx(), a)
                // a pill label beside each end, kept inside the map (it flips side near an edge)
                fun label(text: String, at: Offset, tint: Color) {
                    val t = measurer.measure(text, labelStyle)
                    val pad = 6.dp.toPx(); val w = t.size.width + 2 * pad; val h = t.size.height + pad
                    val gap = 12.dp.toPx()
                    val x = (at.x - w / 2).coerceIn(0f, size.width - w)
                    val y = if (at.y + gap + h <= size.height) at.y + gap else at.y - gap - h
                    drawRoundRect(p.bg.copy(alpha = 0.85f), Offset(x, y), Size(w, h), androidx.compose.ui.geometry.CornerRadius(h / 2))
                    drawRoundRect(tint.copy(alpha = 0.6f), Offset(x, y), Size(w, h), androidx.compose.ui.geometry.CornerRadius(h / 2), style = Stroke(1.dp.toPx()))
                    drawText(t, topLeft = Offset(x + pad, y + pad / 2))
                }
                label("مبدأ: ${COUNTRY_FA_NAME["IR"]}", a, Color(0xFFEAF5F2))
                if (to != null && cc != null) label("خروجی: ${COUNTRY_FA_NAME[cc] ?: cc} ${flag(cc)}", xy(to.first, to.second), p.accent)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("خروجی: " + (cc?.let { "${COUNTRY_FA[it] ?: it} ${flag(it)}" } ?: "نامشخص"), color = p.text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(how, color = p.muted, fontSize = 12.sp)
            }
            Text(statusText(status), color = stateColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        // halo round the button: dim when idle, a sweep while connecting, steady green once connected, a red flash on error
        var since by remember { mutableLongStateOf(clock) }
        LaunchedEffect(status) { since = clock }
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val still = remember { android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
        val mode = haloMode(status, clock - since)
        val spin = if (still) 0f else (clock % 1200L) / 1200f * 360f
        val breathe = if (still) 1f else 0.5f - 0.5f * kotlin.math.cos(2.0 * Math.PI * ((clock % 1600L) / 1600f)).toFloat()
        val blink = still || ((clock - since) % 360L) < 220L
        Box(
            Modifier.fillMaxWidth().semantics { contentDescription = "وضعیت: ${statusText(status)}" }.drawBehind {
                val w = 3.dp.toPx(); val rr = androidx.compose.ui.geometry.CornerRadius(22.dp.toPx())
                fun ring(brush: Brush, width: Float = w) = drawRoundRect(brush, Offset(width / 2, width / 2), Size(size.width - width, size.height - width), rr, style = Stroke(width))
                when (mode) {
                    HaloMode.Idle -> ring(androidx.compose.ui.graphics.SolidColor(p.muted.copy(alpha = 0.3f)))
                    HaloMode.Steady -> { ring(androidx.compose.ui.graphics.SolidColor(Good.copy(alpha = 0.25f)), 3 * w); ring(androidx.compose.ui.graphics.SolidColor(Good)) }
                    HaloMode.Flash -> ring(androidx.compose.ui.graphics.SolidColor(if (blink) Bad else Bad.copy(alpha = 0.2f)))
                    HaloMode.Sweep -> {
                        ring(androidx.compose.ui.graphics.SolidColor(p.accent.copy(alpha = 0.15f + 0.3f * breathe)), 3 * w)
                        if (still) ring(androidx.compose.ui.graphics.SolidColor(p.accent))
                        else ring(object : androidx.compose.ui.graphics.ShaderBrush() {
                            override fun createShader(size: Size) = androidx.compose.ui.graphics.SweepGradientShader(
                                Offset(size.width / 2, size.height / 2), listOf(Color.Transparent, Color.Transparent, p.accent, Color.White), listOf(0f, 0.55f, 0.85f, 1f),
                            ).apply { setLocalMatrix(android.graphics.Matrix().apply { setRotate(spin, size.width / 2, size.height / 2) }) }
                        })
                    }
                }
            }.padding(5.dp),
        ) {
        Box(
            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(18.dp))
                .background(if (connected || status == VpnStatus.Starting) p.field else p.accent)
                .border(1.dp, if (connected) Bad.copy(alpha = 0.5f) else Color.Transparent, RoundedCornerShape(18.dp))
                .clickable(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                when (status) { VpnStatus.Connected -> "قطع اتصال"; VpnStatus.Starting -> "لغو اتصال"; VpnStatus.Paused -> "ادامه"; else -> "اتصال" },
                color = if (connected || status == VpnStatus.Starting) p.text else Color(0xFF062019), fontWeight = FontWeight.Bold, fontSize = 17.sp,
            )
        }
        }
    }
}

enum class HaloMode { Idle, Sweep, Steady, Flash }

/** Look of the halo round the Map & Route button, [ms] after the status last changed. */
fun haloMode(status: VpnStatus, ms: Long): HaloMode = when (status) {
    VpnStatus.Starting -> HaloMode.Sweep
    VpnStatus.Connected -> HaloMode.Steady
    VpnStatus.Error -> if (ms < 1100L) HaloMode.Flash else HaloMode.Idle
    else -> HaloMode.Idle
}

/** Settings › Theme: a small preview of each look; the choice applies at once. */
@Composable
fun ThemePickerCard(current: String, onPick: (String) -> Unit) {
    GCard {
        H("تم")
        for (pair in PALETTES.chunked(2)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (t in pair) {
                val on = t.id == current
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .border(if (on) 2.dp else 1.dp, if (on) t.accent else LocalPalette.current.cardBorder, RoundedCornerShape(16.dp))
                        .clickable { onPick(t.id) }.semantics { contentDescription = "تم ${t.name}" + if (on) "، انتخاب‌شده" else "" }
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ThemePreview(t)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t.name, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, modifier = Modifier.weight(1f))
                        if (on) Box(Modifier.size(10.dp).clip(CircleShape).background(t.accent))
                    }
                }
            }
        }
        Hint("تم همان لحظه عوض می‌شود و روی همه‌ی صفحه‌ها اعمال می‌شود. «کلاسیک» ظاهر نسخه‌های قبل است. در «شیشه‌ی مایع» محو شدن واقعی پس‌زمینه از اندروید ۱۲ به بعد است و روی گوشی‌های قدیمی‌تر ساده‌تر نشان داده می‌شود.")
    }
}

@Composable
private fun ThemePreview(t: Palette) {
    Box(Modifier.fillMaxWidth().height(86.dp).clip(RoundedCornerShape(12.dp)).background(t.bg)) {
        Canvas(Modifier.fillMaxSize()) {
            when (t.id) {
                "glass" -> {
                    drawCircle(Brush.radialGradient(listOf(Color(0xFF6A7DFF).copy(alpha = 0.7f), Color.Transparent), Offset(size.width * 0.85f, size.height * 0.1f), size.width * 0.5f), size.width * 0.5f, Offset(size.width * 0.85f, size.height * 0.1f))
                    drawCircle(Brush.radialGradient(listOf(Color(0xFFFF6FB1).copy(alpha = 0.6f), Color.Transparent), Offset(size.width * 0.1f, size.height * 0.9f), size.width * 0.45f), size.width * 0.45f, Offset(size.width * 0.1f, size.height * 0.9f))
                    drawCircle(Color(0x7A1A1F45), size.height * 0.3f, Offset(size.width / 2, size.height * 0.42f))
                    drawCircle(Color(0xB3FFFFFF), size.height * 0.3f, Offset(size.width / 2, size.height * 0.42f), style = Stroke(1.dp.toPx()))
                }
                "halo" -> {
                    drawCircle(Brush.radialGradient(listOf(t.accent.copy(alpha = 0.35f), Color.Transparent), Offset(size.width / 2, size.height * 0.42f), size.height * 0.5f), size.height * 0.5f, Offset(size.width / 2, size.height * 0.42f))
                    drawCircle(t.accent, size.height * 0.27f, Offset(size.width / 2, size.height * 0.42f), style = Stroke(3.dp.toPx()))
                    drawCircle(Color(0xFF13263B), size.height * 0.2f, Offset(size.width / 2, size.height * 0.42f))
                }
                "route" -> {
                    val step = 6.dp.toPx(); var y = step / 2
                    while (y < size.height * 0.75f) { var x = step / 2; while (x < size.width) { drawCircle(Color(0xFF1F3A35), 1.dp.toPx(), Offset(x, y)); x += step }; y += step }
                    val a = Offset(size.width * 0.72f, size.height * 0.5f); val b = Offset(size.width * 0.25f, size.height * 0.25f)
                    drawPath(Path().apply { moveTo(a.x, a.y); quadraticTo(size.width * 0.5f, 0f, b.x, b.y) }, t.accent, style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f))))
                    drawCircle(t.accent, 3.dp.toPx(), b); drawCircle(Color.White, 3.dp.toPx(), a)
                }
                else -> {
                    drawCircle(Brush.radialGradient(listOf(t.accent.copy(alpha = 0.3f), Color.Transparent), Offset(size.width * 0.85f, 0f), size.width * 0.6f), size.width * 0.6f, Offset(size.width * 0.85f, 0f))
                    drawCircle(Brush.linearGradient(listOf(t.accent, t.accent2)), size.height * 0.24f, Offset(size.width / 2, size.height * 0.42f))
                }
            }
            drawRoundRect(t.card, Offset(size.width * 0.1f, size.height * 0.8f), Size(size.width * 0.8f, size.height * 0.13f), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
        }
    }
}
