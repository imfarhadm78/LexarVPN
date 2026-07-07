package com.lexar.vpn.vpn.amneziawg

import android.content.Context
import com.lexar.vpn.data.model.ConnectionState
import com.lexar.vpn.data.model.VpnEngine
import com.lexar.vpn.vpn.core.VpnTunnelProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AmneziaWG tunnel provider implementation.
 * AmneziaWG is a WireGuard fork with obfuscation capabilities
 * to bypass DPI (Deep Packet Inspection).
 */
@Singleton
class AmneziaWGProvider @Inject constructor(
    @ApplicationContext private val context: Context
) : VpnTunnelProvider {

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _currentServer = MutableStateFlow<String?>(null)
    override val currentServer: StateFlow<String?> = _currentServer.asStateFlow()

    private val _currentPing = MutableStateFlow<Int?>(null)
    override val currentPing: StateFlow<Int?> = _currentPing.asStateFlow()

    private var tunnelService: AmneziaWGTunnelService? = null

    override suspend fun connect(config: String, configId: String, engine: VpnEngine): Result<Unit> {
        return try {
            _connectionState.value = ConnectionState.CONNECTING

            // Parse and validate AmneziaWG config
            val awgConfig = parseAmneziaWGConfig(config)
            if (awgConfig == null) {
                _connectionState.value = ConnectionState.ERROR
                return Result.failure(IllegalArgumentException("Invalid AmneziaWG config"))
            }

            // Create and start tunnel service
            tunnelService = AmneziaWGTunnelService(context, awgConfig)
            val started = tunnelService?.startTunnel() ?: false

            if (started) {
                _connectionState.value = ConnectionState.CONNECTED
                _currentServer.value = configId
                Result.success(Unit)
            } else {
                _connectionState.value = ConnectionState.ERROR
                Result.failure(Exception("Failed to start AmneziaWG tunnel"))
            }
        } catch (e: Exception) {
            _connectionState.value = ConnectionState.ERROR
            Result.failure(e)
        }
    }

    override suspend fun disconnect(): Result<Unit> {
        return try {
            tunnelService?.stopTunnel()
            tunnelService = null
            _connectionState.value = ConnectionState.DISCONNECTED
            _currentServer.value = null
            _currentPing.value = null
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun isConnected(): Boolean {
        return _connectionState.value == ConnectionState.CONNECTED
    }

    override fun getEngineType(): VpnEngine = VpnEngine.AMNEZIAWG

    fun updatePing(ping: Int) {
        _currentPing.value = ping
    }

    private fun parseAmneziaWGConfig(config: String): AmneziaWGConfig? {
        return try {
            val sections = mutableMapOf<String, MutableMap<String, String>>()
            var currentSection: MutableMap<String, String>? = null

            config.lines().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith(";")) {
                    return@forEach
                }

                val sectionMatch = Regex("""^\[(\w+)]""").matchEntire(trimmed)
                if (sectionMatch != null) {
                    currentSection = mutableMapOf()
                    sections[sectionMatch.groupValues[1]] = currentSection!!
                    return@forEach
                }

                val kvMatch = Regex("""^(\w+)\s*=\s*(.+)$""").matchEntire(trimmed)
                if (kvMatch != null && currentSection != null) {
                    currentSection!![kvMatch.groupValues[1]] = kvMatch.groupValues[2].trim()
                }
            }

            val iface = sections["Interface"] ?: return null
            val peer = sections["Peer"] ?: return null

            // AmneziaWG-specific parameters for DPI bypass
            val ja3 = iface["Jc"]?.toIntOrNull() ?: 0
            val jmin = iface["Jmin"]?.toIntOrNull() ?: 0
            val jmax = iface["Jmax"]?.toIntOrNull() ?: 0
            val s1 = iface["S1"]?.toIntOrNull() ?: 0
            val s2 = iface["S2"]?.toIntOrNull() ?: 0
            val h1 = iface["H1"]?.toLongOrNull() ?: 0
            val h2 = iface["H2"]?.toLongOrNull() ?: 0
            val h3 = iface["H3"]?.toLongOrNull() ?: 0
            val h4 = iface["H4"]?.toLongOrNull() ?: 0

            AmneziaWGConfig(
                privateKey = iface["PrivateKey"] ?: return null,
                address = iface["Address"] ?: return null,
                dns = iface["DNS"],
                mtu = iface["MTU"]?.toIntOrNull(),
                peerPublicKey = peer["PublicKey"] ?: return null,
                peerEndpoint = peer["Endpoint"] ?: return null,
                peerAllowedIPs = peer["AllowedIPs"] ?: "0.0.0.0/0, ::/0",
                peerPresharedKey = peer["PresharedKey"],
                // AmneziaWG obfuscation parameters
                ja3 = ja3,
                jmin = jmin,
                jmax = jmax,
                s1 = s1,
                s2 = s2,
                h1 = h1,
                h2 = h2,
                h3 = h3,
                h4 = h4
            )
        } catch (e: Exception) {
            null
        }
    }
}

data class AmneziaWGConfig(
    val privateKey: String,
    val address: String,
    val dns: String?,
    val mtu: Int?,
    val peerPublicKey: String,
    val peerEndpoint: String,
    val peerAllowedIPs: String,
    val peerPresharedKey: String?,
    // AmneziaWG-specific obfuscation parameters
    val ja3: Int = 0,
    val jmin: Int = 0,
    val jmax: Int = 0,
    val s1: Int = 0,
    val s2: Int = 0,
    val h1: Long = 0,
    val h2: Long = 0,
    val h3: Long = 0,
    val h4: Long = 0
)
