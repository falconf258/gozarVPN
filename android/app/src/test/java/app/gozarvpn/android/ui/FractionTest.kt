package app.gozarvpn.android.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FractionTest {
    @Test fun alwaysAFiniteValueBetween0And1() {
        assertEquals(0f, fraction(0, 0)) // the end of a WARP scan: 0/0 was NaN and crashed the app
        assertEquals(0f, fraction(5, 0))
        assertEquals(0f, fraction(Float.NaN, 1f))
        assertEquals(0f, fraction(Float.POSITIVE_INFINITY, 1f))
        assertEquals(0f, fraction(3, -1))
        assertEquals(0f, fraction(-3, 10))
        assertEquals(1f, fraction(12, 10))
        assertEquals(0.5f, fraction(35, 70))
    }
}
