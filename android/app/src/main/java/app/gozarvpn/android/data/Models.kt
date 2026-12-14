package app.gozarvpn.android.data

import kotlinx.serialization.Serializable

/** One saved proxy: [outboundJson] is a ready sing-box outbound/endpoint object. */
@Serializable
data class ConfigEntry(
    val id: String,
    val name: String,
    val protocol: String,
    val groupId: String? = null,
    val favorite: Boolean = false,
    /** "outbound" or "endpoint" (WireGuard lives in sing-box `endpoints`). */
    val kind: String = "outbound",
    val json: String,
)

@Serializable
data class Group(
    val id: String,
    val name: String,
    val sourceUrl: String? = null,
    val addedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class TestResult(
    val ok: Boolean,
    val latencyMs: Long? = null,
    val error: String? = null,
    val at: Long = System.currentTimeMillis(),
)

@Serializable
data class ClashProfile(
    val id: String,
    val name: String,
    /** Subscription URL when it came from a link (for refresh), else null (file / clipboard). */
    val sourceUrl: String? = null,
    val addedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class Settings(
    /** "singbox" | "aether" | "mihomo" | "tor" */
    val engine: String = "singbox",
    /** warp (Tor through Aether's WARP tunnel, no bridges) | auto | obfs4 | webtunnel | snowflake | vanilla */
    val torMode: String = "warp",
    /** Preferred Tor exit country code (e.g. de); empty = any. */
    val torExitCountry: String = "",
    /** The user's own bridge lines (one per line) and whether to use only those. */
    val torCustomBridges: String = "",
    val torOnlyMine: Boolean = false,
    /** smart (tries masque -> wireguard -> gool) | masque | wireguard | gool */
    val aetherProtocol: String = "smart",
    val aetherScan: String = "balanced",
    val aetherNoize: String = "balanced",
    /** AETHER_IP: 4 | 6 | dual */
    val aetherIp: String = "4",
    /** Empty = automatic scan; otherwise a forced endpoint (AETHER_PEER, ip:port). */
    val aetherPeer: String = "",
    val aetherKeepalive: String = "",
    // MASQUE over HTTP/2 gets through where UDP/QUIC is blocked (verified working in Iran).
    val aetherH2: Boolean = true,
    // Off by default: with ECH on, the engine exits at once when DNS returns no HTTPS
    // record for its ECH domain (seen from Iran); fragmenting is unverified there.
    val aetherFragment: Boolean = false,
    val aetherFragSize: String = "",
    val aetherFragDelay: String = "",
    val aetherEch: Boolean = false,
    val aetherQuickReconnect: Boolean = true,
    val aetherDns: String = "",
    val aetherRouteBlock: String = "",
    val aetherRouteDirect: String = "",
    val aetherNoDataCheck: Boolean = false,
    val aetherTlsGroups: String = "",
    val aetherValidateSecs: String = "",
    val aetherReconnectSecs: String = "",
    val aetherNoProfileRetry: Boolean = false,
    val aetherLogLevel: String = "info",
    /** Aether 2.5.0 AETHER_NAT64: how WARP×2 (gool) reaches its inner hop: auto | NL | GB | FI | US | off. */
    val aetherNat64: String = "auto",
    /** Aether 2.5.0 AETHER_HANDSHAKE_VIA: two-letter region whose Psiphon makes the HTTP/3 handshake ("" = off). */
    val aetherHandshakeVia: String = "",
    /** Aether 2.5.0 AETHER_OPENER: auto | stun | quic-v2 | off. */
    val aetherOpener: String = "auto",
    /** Look of the app: classic (up to 0.15.11) | halo | glass | route. Existing installs keep classic; new ones start on halo (Repo). */
    val uiTheme: String = "classic",
    /** Split tunnelling: all | only (just [perAppPackages] use the VPN) | except (all but them). */
    val perAppMode: String = "all",
    val perAppPackages: List<String> = emptyList(),
    /** Traffic routing: all | iran (Iranian sites and IPs direct, the rest via VPN) | custom (only routeProxy via VPN). */
    val routingMode: String = "iran",
    /** Pause the VPN while one of these apps is in front (apps that refuse to run with any VPN on). */
    val autoPauseApps: Boolean = false,
    val autoPausePackages: List<String> = emptyList(),
    /** The user's own lists, one domain / IP / CIDR per line. */
    val routeDirect: String = "",
    val routeProxy: String = "",
    /** Clash/mihomo subscription; the downloaded text lives in files/mihomo/profile.txt. */
    val clashUrl: String = "",
    /** url-test | fallback | load-balance | select */
    val clashGroupType: String = "url-test",
    /** Saved Clash configs (text copied into files/mihomo/profiles/<id>.yaml) and the active one. */
    val clashProfiles: List<ClashProfile> = emptyList(),
    val clashActive: String = "",
    /** Regex that limits which servers the Clash group uses (mihomo `filter`), e.g. "🇩🇪|Germany". */
    val clashFilter: String = "",
    /** Server picked by hand in the Clash list (applied when the group type is select). */
    val clashSelected: String = "",
    /** V2ray/Xray: connect to the fastest tested server and switch when it stops answering. */
    val v2rayAuto: Boolean = false,
    /** Psiphon (run by the Aether core): "aether" = Aether(WARP) -> Psiphon, "only" = plain Psiphon. */
    val psiphonRoute: String = "aether",
    /** auto | cdn (CDN-fronted only, for networks that block the rest) | direct */
    val psiphonMode: String = "auto",
    /** Exit country code (e.g. DE); empty = Psiphon picks the fastest. */
    val psiphonRegion: String = "",
    /** V2ray/Xray: try ClientHello-splitting variants on connect and keep the one that works per server. */
    val dpiSmart: Boolean = false,
    /** Send IPv6 into the tunnel too (dropped there) so it can't leak around the VPN. */
    val blockIpv6Leak: Boolean = true,
    /** Restart a child engine that dies while connected, up to this many times (0 = off). */
    val reconnectAttempts: Int = 5,
    /** When a running connection drops, keep the TUN up as a blackhole instead of letting traffic leak. */
    val killSwitch: Boolean = false,
    /** App updates from GitHub Releases: check on start, and offer test (pre-release) versions too. */
    val autoUpdateCheck: Boolean = true,
    val updateBeta: Boolean = false,
    /** "Don't show again" was chosen for this version; a newer one is offered again. */
    val updateSkip: String = "",
    /** The app version whose "what's new" was shown (or that was freshly installed). */
    val lastSeenVersion: String = "",
    /** Last time GitHub was asked (millis), and the newest version found then if it was newer than the app. */
    val updateLastCheck: Long = 0,
    val updateLatest: String = "",
    /** A status-bar notice for a new version (also checked while the VPN runs), and the version it was last shown for. */
    val updateNotify: Boolean = true,
    val updateNotified: String = "",
)

@Serializable
data class AppState(
    val settings: Settings = Settings(),
    val configs: List<ConfigEntry> = emptyList(),
    val groups: List<Group> = emptyList(),
    val activeId: String? = null,
    val results: Map<String, TestResult> = emptyMap(),
    /** Anti-DPI profile per config id: picked by hand (always wins) / last one that worked. */
    val dpiManual: Map<String, String> = emptyMap(),
    val dpiLearned: Map<String, String> = emptyMap(),
    /** The last WARP scan that found something, kept so another address can be picked without scanning. */
    val warpScan: WarpScanSaved? = null,
)

/** Best endpoints of a WARP scan and its AmneziaWG template (which holds the WARP private key, like the WARP config itself). */
@Serializable
data class WarpScanSaved(val time: Long, val conf: String, val hits: List<WarpScan.Hit>) {
    /** Addresses can stop working over time: older than a day is shown as "old", still usable. */
    fun isOld(now: Long) = now - time > 24 * 3600_000L
}
