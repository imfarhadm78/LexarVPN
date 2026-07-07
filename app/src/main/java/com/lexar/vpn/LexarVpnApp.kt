package com.lexar.vpn

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class LexarVpnApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: LexarVpnApp
            private set
    }
}
