package com.lexar.vpn.vpn.core

import com.lexar.vpn.data.model.ConnectionState
import com.lexar.vpn.data.model.VpnEngine
import kotlinx.coroutines.flow.StateFlow

/**
 * Abstraction layer for VPN tunnel providers.
 * Both WireGuard and AmneziaWG implement this interface.
 */
interface VpnTunnelProvider {

    /**
     * Current connection state.
     */
    val connectionState: StateFlow<ConnectionState>

    /**
     * Current server name.
     */
    val currentServer: StateFlow<String?>

    /**
     * Current ping in milliseconds.
     */
    val currentPing: StateFlow<Int?>

    /**
     * Start the VPN tunnel with the given config.
     */
    suspend fun connect(config: String, configId: String, engine: VpnEngine): Result<Unit>

    /**
     * Stop the VPN tunnel.
     */
    suspend fun disconnect(): Result<Unit>

    /**
     * Check if the VPN is currently connected.
     */
    fun isConnected(): Boolean

    /**
     * Get the engine type this provider supports.
     */
    fun getEngineType(): VpnEngine
}
