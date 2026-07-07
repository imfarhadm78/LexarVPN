package com.lexar.vpn.domain.usecase

import com.lexar.vpn.data.model.ConnectionState
import com.lexar.vpn.data.model.VpnConfig
import com.lexar.vpn.data.model.VpnEngine
import com.lexar.vpn.data.repository.ConfigRepository
import com.lexar.vpn.vpn.amneziawg.AmneziaWGProvider
import com.lexar.vpn.vpn.wireguard.WireGuardProvider
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConnectUseCase @Inject constructor(
    private val configRepository: ConfigRepository,
    private val wireGuardProvider: WireGuardProvider,
    private val amneziaWGProvider: AmneziaWGProvider
) {
    val connectionState: StateFlow<ConnectionState>
        get() = wireGuardProvider.connectionState

    val currentServer: StateFlow<String?>
        get() = wireGuardProvider.currentServer

    val currentPing: StateFlow<Int?>
        get() = wireGuardProvider.currentPing

    suspend fun connect(configId: String, engine: VpnEngine): Result<Unit> {
        val config = configRepository.getDecryptedConfig(configId)
            ?: return Result.failure(Exception("Config not found"))

        return when (engine) {
            VpnEngine.WIREGUARD -> wireGuardProvider.connect(config, configId, engine)
            VpnEngine.AMNEZIAWG -> amneziaWGProvider.connect(config, configId, engine)
        }
    }

    suspend fun disconnect(): Result<Unit> {
        val results = mutableListOf<Result<Unit>>()

        if (wireGuardProvider.isConnected()) {
            results.add(wireGuardProvider.disconnect())
        }

        if (amneziaWGProvider.isConnected()) {
            results.add(amneziaWGProvider.disconnect())
        }

        return if (results.all { it.isSuccess }) {
            Result.success(Unit)
        } else {
            results.firstOrNull { it.isFailure } ?: Result.success(Unit)
        }
    }

    fun isConnected(): Boolean {
        return wireGuardProvider.isConnected() || amneziaWGProvider.isConnected()
    }
}
