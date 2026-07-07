package com.lexar.vpn.vpn.wireguard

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
 * WireGuard tunnel provider implementation.
 * Uses the official wireguard-android library.
 */
@Singleton
class WireGuardProvider @Inject constructor(
    @ApplicationContext private val context: Context
) : VpnTunnelProvider {

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _currentServer = MutableStateFlow<String?>(null)
    override val currentServer: StateFlow<String?> = _currentServer.asStateFlow()

    private val _currentPing = MutableStateFlow<Int?>(null)
    override val currentPing: StateFlow<Int?> = _currentPing.asStateFlow()

    private var tunnelService: WireGuardTunnelService? = null

    override suspend fun connect(config: String, configId: String, engine: VpnEngine): Result<Unit> {
        return try {
            _connectionState.value = ConnectionState.CONNECTING

            // Parse and validate WireGuard config
            val wgConfig = parseWireGuardConfig(config)
            if (wgConfig == null) {
                _connectionState.value = ConnectionState.ERROR
                return Result.failure(IllegalArgumentException("Invalid WireGuard config"))
            }

            // Create and start tunnel service
            tunnelService = WireGuardTunnelService(context, wgConfig)
            val started = tunnelService?.startTunnel() ?: false

            if (started) {
                _connectionState.value = ConnectionState.CONNECTED
                _currentServer.value = configId
                Result.success(Unit)
            } else {
                _connectionState.value = ConnectionState.ERROR
                Result.failure(Exception("Failed to start WireGuard tunnel"))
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

    override fun getEngineType(): VpnEngine = VpnEngine.WIREGUARD

    /**
     * Update ping value (called by ping measurement).
     */
    fun updatePing(ping: Int) {
        _currentPing.value = ping
    }

    private fun parseWireGuardConfig(config: String): WireGuardConfig? {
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

            WireGuardConfig(
                privateKey = iface["PrivateKey"] ?: return null,
                address = iface["Address"] ?: return null,
                dns = iface["DNS"],
                mtu = iface["MTU"]?.toIntOrNull(),
                peerPublicKey = peer["PublicKey"] ?: return null,
                peerEndpoint = peer["Endpoint"] ?: return null,
                peerAllowedIPs = peer["AllowedIPs"] ?: "0.0.0.0/0, ::/0",
                peerPresharedKey = peer["PresharedKey"]
            )
        } catch (e: Exception) {
            null
        }
    }
}

data class WireGuardConfig(
    val privateKey: String,
    val address: String,
    val dns: String?,
    val mtu: Int?,
    val peerPublicKey: String,
    val peerEndpoint: String,
    val peerAllowedIPs: String,
    val peerPresharedKey: String?
)
