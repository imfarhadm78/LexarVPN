package com.lexar.vpn.domain.usecase

import com.lexar.vpn.data.model.VpnConfig
import com.lexar.vpn.data.model.VpnEngine
import com.lexar.vpn.data.repository.ConfigRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImportConfigUseCase @Inject constructor(
    private val configRepository: ConfigRepository
) {
    /**
     * Import a config from text content.
     */
    suspend fun importFromText(
        configText: String,
        name: String,
        engine: VpnEngine
    ): Result<VpnConfig> {
        return configRepository.importConfig(configText, name, engine)
    }

    /**
     * Import a config from a file path.
     */
    suspend fun importFromFile(
        fileContent: String,
        name: String,
        engine: VpnEngine
    ): Result<VpnConfig> {
        return configRepository.importConfig(fileContent, name, engine)
    }

    /**
     * Get all user configs.
     */
    fun getUserConfigs() = configRepository.getUserConfigs()

    /**
     * Delete a config.
     */
    suspend fun deleteConfig(configId: String) {
        configRepository.deleteConfig(configId)
    }
}
