package com.lexar.vpn.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.lexar.vpn.data.model.VpnConfigEntity

@Database(
    entities = [VpnConfigEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LexarVpnDatabase : RoomDatabase() {
    abstract fun vpnConfigDao(): VpnConfigDao
}
