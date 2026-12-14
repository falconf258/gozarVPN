package app.gozarvpn.android.ui

import app.gozarvpn.android.data.Settings
import app.gozarvpn.android.data.Tester
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import app.gozarvpn.android.vpn.VpnStatus
import org.junit.Test

class ThemeRouteTest {
    private fun cell(lon: Float, lat: Float) =
        WorldMap.land(((WorldMap.LAT0 - lat) / WorldMap.STEP).toInt(), ((lon - WorldMap.LON0) / WorldMap.STEP).toInt())

    @Test fun mapKnowsLandFromSea() {
        assertTrue(cell(51.4f, 33f))   // Iran
        assertTrue(cell(10f, 50f))     // Germany
        assertFalse(cell(-35f, 40f))   // mid-Atlantic
        assertFalse(cell(65f, 15f))    // Arabian Sea
    }

    @Test fun realExitWinsOverSettings() {
        val s = Settings(engine = "aether", aetherHandshakeVia = "NL", aetherH2 = false)
        assertEquals("DE", routeTarget(s, Tester.ExitInfo("1.2.3.4", "DE", warp = false), connected = true).first)
    }

    @Test fun warpExitUsesDataCentre() {
        // WARP reports loc=IR from Iran; the data centre still says where traffic leaves
        val s = Settings(engine = "aether")
        assertEquals("DE", routeTarget(s, Tester.ExitInfo("104.28.1.1", "IR", warp = true, colo = "FRA"), connected = true).first)
    }

    @Test fun settingsGiveTheTargetBeforeConnecting() {
        assertEquals("DE", routeTarget(Settings(engine = "aether", aetherHandshakeVia = "DE", aetherH2 = false), null, false).first)
        // handshake-via does nothing over HTTP/2, so it is not shown
        assertNull(routeTarget(Settings(engine = "aether", aetherHandshakeVia = "DE", aetherH2 = true), null, false).first)
        assertEquals("NL", routeTarget(Settings(engine = "aether", aetherProtocol = "gool", aetherNat64 = "NL"), null, false).first)
        assertEquals("GB", routeTarget(Settings(engine = "psiphon", psiphonRegion = "gb"), null, false).first)
        assertNull(routeTarget(Settings(engine = "singbox"), null, false).first)
    }

    @Test fun unknownThemeFallsBackToClassic() {
        assertEquals("classic", paletteOf("nope").id)
        assertEquals("classic", Settings().uiTheme) // existing installs keep their look
    }

    @Test fun haloFollowsTheConnection() {
        assertEquals(HaloMode.Idle, haloMode(VpnStatus.Stopped, 5000))
        assertEquals(HaloMode.Sweep, haloMode(VpnStatus.Starting, 0))
        assertEquals(HaloMode.Steady, haloMode(VpnStatus.Connected, 99999))
        assertEquals(HaloMode.Flash, haloMode(VpnStatus.Error, 300))
        assertEquals(HaloMode.Idle, haloMode(VpnStatus.Error, 2000)) // the red flash is short
    }
}