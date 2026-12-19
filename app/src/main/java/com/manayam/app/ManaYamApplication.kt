package com.manayam.app

import android.app.Application
import android.util.Log
import com.manayam.app.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ManaYamApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val container: AppContainer by lazy {
        AppContainer(this)
    }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            runCatching {
                container.channelRepository.ensureDefaultChannelsSeeded()
            }.onFailure { error ->
                Log.e(TAG, "Gagal memastikan kanal penjualan default tersedia", error)
            }
        }
    }

    private companion object {
        const val TAG = "ManaYamApplication"
    }
}
