package com.lexar.vpn.data.repository

import android.content.Context
import com.lexar.vpn.crypto.ConfigParser
import com.lexar.vpn.crypto.KeystoreManager
import com.lexar.vpn.crypto.NativeCrypto
import com.lexar.vpn.data.local.VpnConfigDao
import com.lexar.vpn.data.model.VpnConfig
import com.lexar.vpn.data.model.VpnConfigEntity
import com.lexar.vpn.data.model.VpnEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConfigRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val vpnConfigDao: VpnConfigDao
) {
    private val keystoreManager = KeystoreManager()
    private val devicePassword by lazy { keystoreManager.generateDevicePassword() }

    /**
     * Get all configs as UI models.
     */
    fun getAllConfigs(): Flow<List<VpnConfig>> {
        return vpnConfigDao.getAllConfigs().map { entities ->
            entities.map { it.toUiModel() }
        }
    }

    /**
     * Get built-in configs.
     */
    fun getBuiltInConfigs(): Flow<List<VpnConfig>> {
        return vpnConfigDao.getBuiltInConfigs().map { entities ->
            entities.map { it.toUiModel() }
        }
    }

    /**
     * Get user-imported configs.
     */
    fun getUserConfigs(): Flow<List<VpnConfig>> {
        return vpnConfigDao.getUserConfigs().map { entities ->
            entities.map { it.toUiModel() }
        }
    }

    /**
     * Import a config from text (QR scan or file).
     */
    suspend fun importConfig(
        configText: String,
        name: String,
        engine: VpnEngine
    ): Result<VpnConfig> {
        return try {
            // Validate config
            if (!ConfigParser.isValidConfig(configText)) {
                return Result.failure(IllegalArgumentException("Invalid WireGuard config"))
            }

            // Encrypt config
            val encryptedData = NativeCrypto.encryptConfig(configText, devicePassword)

            // Create entity
            val entity = VpnConfigEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                encryptedConfigData = encryptedData,
                isBuiltIn = false,
                engine = engine
            )

            // Save to database
            vpnConfigDao.insertConfig(entity)

            Result.success(entity.toUiModel())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Get decrypted config for connecting.
     */
    suspend fun getDecryptedConfig(configId: String): String? {
        return try {
            val entity = vpnConfigDao.getConfigById(configId) ?: return null
            NativeCrypto.decryptConfig(entity.encryptedConfigData, devicePassword)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Delete a config.
     */
    suspend fun deleteConfig(configId: String) {
        vpnConfigDao.deleteConfigById(configId)
    }

    /**
     * Initialize built-in configs from encrypted assets.
     */
    suspend fun initializeBuiltInConfigs() {
        val count = vpnConfigDao.getConfigCount()
        if (count > 0) return

        try {
            // Read configs metadata
            val metadataJson = context.assets.open("configs/configs.json").bufferedReader().use {
                it.readText()
            }
            val configsArray = org.json.JSONArray(metadataJson)

            for (i in 0 until configsArray.length()) {
                val configObj = configsArray.getJSONObject(i)
                val name = configObj.getString("name")
                val engine = when (configObj.getString("engine")) {
                    "WIREGUARD" -> VpnEngine.WIREGUARD
                    "AMNEZIAWG" -> VpnEngine.AMNEZIAWG
                    else -> VpnEngine.WIREGUARD
                }
                val encryptedFile = configObj.getString("encryptedFile")

                // Read encrypted file from assets
                val encryptedData = context.assets.open("configs/$encryptedFile").use {
                    it.readBytes()
                }

                // Store encrypted data in database
                vpnConfigDao.insertConfig(
                    VpnConfigEntity(
                        id = "builtin-${engine.name.lowercase()}",
                        name = name,
                        encryptedConfigData = encryptedData,
                        isBuiltIn = true,
                        engine = engine
                    )
                )
            }
        } catch (e: Exception) {
            // Assets not available or empty - this is OK for development
            // The app will work without built-in configs
        }
    }

    private fun VpnConfigEntity.toUiModel(): VpnConfig {
        return VpnConfig(
            id = id,
            name = name,
            isBuiltIn = isBuiltIn,
            engine = engine
        )
    }
}
