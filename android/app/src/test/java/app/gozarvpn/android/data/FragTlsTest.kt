package app.gozarvpn.android.data

import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Live network check, skipped unless GOZAR_NET_TESTS=1. GET only: no WARP account is made. */
class FragTlsTest {
    @Test
    fun reachesRegistrationApiWithFragmentedHello() {
        assumeTrue(System.getenv("GOZAR_NET_TESTS") == "1")
        val r = FragTls.request("https://api.cloudflareclient.com/v0a2158/reg", "GET", mapOf("User-Agent" to "okhttp/3.12.1"), null)
        assertEquals(404, r.code) // GET on the sign-up path: the server answered over verified TLS
    }

    @Test(expected = java.io.IOException::class)
    fun rejectsWrongCertificate() {
        assumeTrue(System.getenv("GOZAR_NET_TESTS") == "1")
        // 8.8.8.8 serves Google's certificate, not one for api.cloudflareclient.com
        FragTls.request("https://api.cloudflareclient.com/v0a2158/reg", "GET", emptyMap(), null, ips = listOf("8.8.8.8"))
    }
}
