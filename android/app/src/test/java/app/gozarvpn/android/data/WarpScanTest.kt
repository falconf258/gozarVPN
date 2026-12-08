package app.gozarvpn.android.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WarpScanTest {
    @Test fun accountFromStoredWarpEndpoint() {
        val warp = """{"type":"wireguard","address":["172.16.0.2/32","2606:4700::1/128"],"private_key":"PRIV",
            "peers":[{"address":"162.159.192.1","port":2408,"public_key":"PUB"}]}"""
        val a = WarpScan.account(warp)
        assertEquals("PRIV", a["private_key"]!!.jsonPrimitive.content)
        assertEquals("PUB", a["peer_public_key"]!!.jsonPrimitive.content)
        assertEquals("172.16.0.2", a["ipv4"]!!.jsonPrimitive.content)
        assertEquals("2606:4700::1", a["ipv6"]!!.jsonPrimitive.content)
    }

    private fun fixture(name: String) =
        Json.parseToJsonElement(javaClass.getResource("/warpscan/$name")!!.readText()).jsonObject

    // the result of a real warpscout 0.18 scan on this network (70 endpoints, 57 working)
    @Test fun parsesRealAwgResult() {
        val r = WarpScan.parse(fixture("done-awg.json"), null)
        assertEquals(70, r.total)
        assertEquals(57, r.working.size)
        assertEquals(0, r.torn)
        assertEquals("8.34.70.250:1701", r.working.first().endpoint)
        val loss = r.working.map { it.lossPct ?: 100.0 }
        assertEquals(loss.sorted(), loss)
    }

    @Test fun parsesRealWgResultAndNullLists() {
        assertEquals(2, WarpScan.parse(fixture("done-wg.json"), null).working.size)
        val empty = Json.parseToJsonElement("""{"total":70,"working":null,"torn":null,"picks":null,"best":null}""").jsonObject
        val r = WarpScan.parse(empty, null)
        assertEquals(0, r.working.size); assertEquals(0, r.torn)
    }

    @Test fun confForSwapsOnlyTheEndpoint() {
        val tpl = "[Interface]\nPrivateKey = k\nJc = 4\n[Peer]\nPublicKey = p\nEndpoint = 1.1.1.1:2408\n"
        val out = WarpScan.confFor(tpl, "188.114.96.116:4500")
        assertTrue(out.contains("Endpoint = 188.114.96.116:4500\n"))
        assertEquals(tpl.replace("1.1.1.1:2408", "188.114.96.116:4500"), out)
    }
}
