package com.lexar.vpn.ui.addserver

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lexar.vpn.data.model.VpnEngine
import com.lexar.vpn.domain.usecase.ImportConfigUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddServerViewModel @Inject constructor(
    private val importConfigUseCase: ImportConfigUseCase
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _serverName = MutableStateFlow("")
    val serverName: StateFlow<String> = _serverName.asStateFlow()

    private val _selectedEngine = MutableStateFlow(VpnEngine.WIREGUARD)
    val selectedEngine: StateFlow<VpnEngine> = _selectedEngine.asStateFlow()

    private val _configText = MutableStateFlow("")
    val configText: StateFlow<String> = _configText.asStateFlow()

    private val _importResult = MutableStateFlow<ImportResult>(ImportResult.Idle)
    val importResult: StateFlow<ImportResult> = _importResult.asStateFlow()

    fun selectTab(tab: Int) {
        _selectedTab.value = tab
    }

    fun updateServerName(name: String) {
        _serverName.value = name
    }

    fun updateSelectedEngine(engine: VpnEngine) {
        _selectedEngine.value = engine
    }

    fun updateConfigText(text: String) {
        _configText.value = text
    }

    fun importFromQr(content: String) {
        _configText.value = content
        importConfig()
    }

    fun importConfig() {
        viewModelScope.launch {
            val name = _serverName.value.trim()
            if (name.isEmpty()) {
                _importResult.value = ImportResult.Error("Please enter a name")
                return@launch
            }

            if (_configText.value.isEmpty()) {
                _importResult.value = ImportResult.Error("Please provide a config")
                return@launch
            }

            _importResult.value = ImportResult.Loading

            val result = importConfigUseCase.importFromText(
                configText = _configText.value,
                name = name,
                engine = _selectedEngine.value
            )

            result.fold(
                onSuccess = { config ->
                    _importResult.value = ImportResult.Success
                    _serverName.value = ""
                    _configText.value = ""
                },
                onFailure = { error ->
                    _importResult.value = ImportResult.Error(
                        error.message ?: "Failed to import config"
                    )
                }
            )
        }
    }

    fun resetResult() {
        _importResult.value = ImportResult.Idle
    }
}

sealed class ImportResult {
    data object Idle : ImportResult()
    data object Loading : ImportResult()
    data object Success : ImportResult()
    data class Error(val message: String) : ImportResult()
}
