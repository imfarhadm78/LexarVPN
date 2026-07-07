package com.lexar.vpn.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.lexar.vpn.data.model.VpnConfigEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VpnConfigDao {

    @Query("SELECT * FROM vpn_configs ORDER BY createdAt ASC")
    fun getAllConfigs(): Flow<List<VpnConfigEntity>>

    @Query("SELECT * FROM vpn_configs WHERE id = :id")
    suspend fun getConfigById(id: String): VpnConfigEntity?

    @Query("SELECT * FROM vpn_configs WHERE isBuiltIn = 1")
    fun getBuiltInConfigs(): Flow<List<VpnConfigEntity>>

    @Query("SELECT * FROM vpn_configs WHERE isBuiltIn = 0")
    fun getUserConfigs(): Flow<List<VpnConfigEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfig(config: VpnConfigEntity)

    @Update
    suspend fun updateConfig(config: VpnConfigEntity)

    @Delete
    suspend fun deleteConfig(config: VpnConfigEntity)

    @Query("DELETE FROM vpn_configs WHERE id = :id")
    suspend fun deleteConfigById(id: String)

    @Query("SELECT COUNT(*) FROM vpn_configs")
    suspend fun getConfigCount(): Int
}
