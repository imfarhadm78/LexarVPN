package com.lexar.vpn.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class VpnEngine {
    WIREGUARD,
    AMNEZIAWG
}

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

@Entity(tableName = "vpn_configs")
data class VpnConfigEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val encryptedConfigData: ByteArray,
    val isBuiltIn: Boolean = false,
    val engine: VpnEngine = VpnEngine.WIREGUARD,
    val createdAt: Long = System.currentTimeMillis()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is VpnConfigEntity) return false
        return id == other.id
    }

    override fun hashCode(): Int {
        return id.hashCode()
    }
}

data class VpnConfig(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean,
    val engine: VpnEngine,
    val ping: Int? = null,
    val isSelected: Boolean = false
)

data class ParsedWireGuardConfig(
    val privateKey: String,
    val publicKey: String,
    val address: String,
    val dns: String?,
    val mtu: Int?,
    val peerPublicKey: String,
    val peerEndpoint: String,
    val peerAllowedIPs: String,
    val peerPresharedKey: String?
)

data class InstalledApp(
    val packageName: String,
    val appName: String,
    val isExcludedFromVpn: Boolean = false
)
