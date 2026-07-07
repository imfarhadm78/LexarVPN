package com.lexar.vpn.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexar.vpn.data.model.ConnectionState
import com.lexar.vpn.data.model.VpnConfig
import com.lexar.vpn.data.model.VpnEngine
import com.lexar.vpn.data.repository.ConfigRepository
import com.lexar.vpn.domain.usecase.ConnectUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val connectUseCase: ConnectUseCase,
    private val configRepository: ConfigRepository
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = connectUseCase.connectionState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ConnectionState.DISCONNECTED)

    val currentServer: StateFlow<String?> = connectUseCase.currentServer

    val currentPing: StateFlow<Int?> = connectUseCase.currentPing

    val configs: StateFlow<List<VpnConfig>> = configRepository.getAllConfigs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedConfigId = MutableStateFlow<String?>(null)
    val selectedConfigId: StateFlow<String?> = _selectedConfigId.asStateFlow()

    private val _selectedEngine = MutableStateFlow(VpnEngine.WIREGUARD)
    val selectedEngine: StateFlow<VpnEngine> = _selectedEngine.asStateFlow()

    private val _showSplash = MutableStateFlow(true)
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    init {
        viewModelScope.launch {
            configRepository.initializeBuiltInConfigs()
        }
    }

    fun onSplashComplete() {
        _showSplash.value = false
    }

    fun selectConfig(configId: String) {
        _selectedConfigId.value = configId
    }

    fun selectEngine(engine: VpnEngine) {
        _selectedEngine.value = engine
    }

    fun toggleConnection() {
        viewModelScope.launch {
            if (connectUseCase.isConnected()) {
                connectUseCase.disconnect()
            } else {
                val configId = _selectedConfigId.value ?: configs.value.firstOrNull()?.id
                if (configId != null) {
                    connectUseCase.connect(configId, _selectedEngine.value)
                }
            }
        }
    }
}
