package app.gozarvpn.android.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewTest {
    @Test fun onlyAfterAnUpdate() {
        assertFalse(WhatsNew.shouldShow("", "0.15.1", freshInstall = true))
        assertTrue(WhatsNew.shouldShow("", "0.15.1", freshInstall = false)) // updated from a version without this field
        assertTrue(WhatsNew.shouldShow("0.15.0", "0.15.1", freshInstall = false))
        assertFalse(WhatsNew.shouldShow("0.15.1", "0.15.1", freshInstall = false))
    }
}
