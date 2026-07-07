package com.lexar.vpn.ui.servers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexar.vpn.data.model.VpnConfig
import com.lexar.vpn.data.repository.ConfigRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ServersViewModel @Inject constructor(
    private val configRepository: ConfigRepository
) : ViewModel() {

    val configs: StateFlow<List<VpnConfig>> = configRepository.getAllConfigs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _sortByPing = MutableStateFlow(false)
    val sortByPing: StateFlow<Boolean> = _sortByPing.asStateFlow()

    private val _pings = MutableStateFlow<Map<String, Int>>(emptyMap())
    val pings: StateFlow<Map<String, Int>> = _pings.asStateFlow()

    fun toggleSortByPing() {
        _sortByPing.value = !_sortByPing.value
    }

    fun testPing(configId: String) {
        viewModelScope.launch {
            // Simulate ping test
            val ping = (50..200).random()
            _pings.value = _pings.value + (configId to ping)
        }
    }

    fun testAllPings() {
        viewModelScope.launch {
            configs.value.forEach { config ->
                testPing(config.id)
            }
        }
    }

    fun deleteConfig(configId: String) {
        viewModelScope.launch {
            configRepository.deleteConfig(configId)
        }
    }
}
