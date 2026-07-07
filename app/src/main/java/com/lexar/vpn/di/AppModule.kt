package com.lexar.vpn.di

import android.content.Context
import androidx.room.Room
import com.lexar.vpn.data.local.LexarVpnDatabase
import com.lexar.vpn.data.local.VpnConfigDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LexarVpnDatabase {
        return Room.databaseBuilder(
            context,
            LexarVpnDatabase::class.java,
            "lexar_vpn_database"
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    @Singleton
    fun provideVpnConfigDao(database: LexarVpnDatabase): VpnConfigDao {
        return database.vpnConfigDao()
    }
}
