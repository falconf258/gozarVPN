package app.gozarvpn.android.data

import app.gozarvpn.android.ui.ago
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WarpScanSavedTest {
    private fun hit(ep: String, loss: Double?, ping: Double?) = WarpScan.Hit(ep, "FRA", "Frankfurt", ping, ping, loss)
    private val hits = listOf(hit("1.1.1.1:2408", 0.0, 200.0), hit("2.2.2.2:500", 0.0, 230.0), hit("3.3.3.3:1701", 10.0, 190.0))

    @Test fun survivesSaveAndLoad() {
        val json = Json { ignoreUnknownKeys = true }
        val s = AppState(warpScan = WarpScanSaved(1_000L, "[Interface]\nJc = 4\n", hits))
        val back = json.decodeFromString(AppState.serializer(), json.encodeToString(AppState.serializer(), s))
        assertEquals(s.warpScan, back.warpScan)
        // a state.json written before this field existed still loads
        assertNull(json.decodeFromString(AppState.serializer(), "{}").warpScan)
    }

    @Test fun nextWrapsRoundAndStartsAtTheBest() {
        assertEquals("1.1.1.1:2408", WarpScan.next(hits, null)!!.endpoint)
        assertEquals("1.1.1.1:2408", WarpScan.next(hits, "9.9.9.9:1")!!.endpoint) // a profile not from the scan
        assertEquals("2.2.2.2:500", WarpScan.next(hits, "1.1.1.1:2408")!!.endpoint)
        assertEquals("1.1.1.1:2408", WarpScan.next(hits, "3.3.3.3:1701")!!.endpoint)
        assertNull(WarpScan.next(hits.take(1), "1.1.1.1:2408")) // nothing else to try
        assertNull(WarpScan.next(emptyList(), null))
    }

    @Test fun oldAfterADay() {
        val s = WarpScanSaved(0L, "", hits)
        assertFalse(s.isOld(23 * 3600_000L))
        assertTrue(s.isOld(25 * 3600_000L))
    }

    @Test fun agoText() {
        assertEquals("همین الان", ago(0, 30_000))
        assertEquals("5 دقیقه پیش", ago(0, 5 * 60_000))
        assertEquals("3 ساعت پیش", ago(0, 3 * 3600_000))
        assertEquals("2 روز پیش", ago(0, 49 * 3600_000))
        assertEquals("همین الان", ago(10_000, 0)) // clock moved back
    }
}
