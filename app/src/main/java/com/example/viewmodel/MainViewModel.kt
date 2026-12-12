package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeviceInfo
import com.example.data.DeviceInfoHelper
import com.example.data.ModuleRepository
import com.example.model.ModuleLaunchResult
import com.example.model.ModuleUiItem
import com.example.shizuku.ShizukuConnectionInfo
import com.example.shizuku.ShizukuHelper
import com.example.shizuku.ShizukuStatus
import com.example.shizuku.SystemTweaksState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab {
    MODULES,
    TWEAKS
}

sealed interface UiFeedbackEvent {
    data class Snackbar(val message: String) : UiFeedbackEvent
    data class Toast(val message: String) : UiFeedbackEvent
}

data class MainUiState(
    val selectedTab: AppTab = AppTab.MODULES,
    val deviceInfo: DeviceInfo,
    val shizukuInfo: ShizukuConnectionInfo = ShizukuConnectionInfo(),
    val allModules: List<ModuleUiItem> = emptyList(),
    val searchQuery: String = "",
    val showOnlyCompatible: Boolean = false,
    val tweaksState: SystemTweaksState = SystemTweaksState(),
    val isRefreshing: Boolean = false
) {
    private val filteredModules: List<ModuleUiItem>
        get() = allModules.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.module.name.contains(searchQuery, ignoreCase = true) ||
                item.module.description.contains(searchQuery, ignoreCase = true) ||
                item.module.packageName.contains(searchQuery, ignoreCase = true)
            val matchesCompat = !showOnlyCompatible || item.isCompatibleWithDevice
            matchesQuery && matchesCompat
        }

    val installedModules: List<ModuleUiItem>
        get() = filteredModules.filter { it.isInstalled }

    val availableModules: List<ModuleUiItem>
        get() = filteredModules.filter { !it.isInstalled }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val deviceInfoHelper = DeviceInfoHelper(application)
    private val moduleRepository = ModuleRepository(application)
    private val shizukuHelper = ShizukuHelper(application)

    private val _uiState = MutableStateFlow(
        MainUiState(deviceInfo = deviceInfoHelper.detect())
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiFeedbackEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiFeedbackEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            shizukuHelper.connectionInfo.collect { info ->
                _uiState.update { it.copy(shizukuInfo = info) }
                if (info.isReady) {
                    refreshTweaksState()
                }
            }
        }
        refreshAll()
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            val deviceInfo = withContext(Dispatchers.Default) { deviceInfoHelper.detect() }
            val modules = withContext(Dispatchers.IO) { moduleRepository.loadModules(deviceInfo) }
            shizukuHelper.refreshStatus()
            val tweaks = shizukuHelper.readCurrentTweaksState()
            _uiState.update {
                it.copy(
                    deviceInfo = deviceInfo,
                    allModules = modules,
                    tweaksState = tweaks,
                    isRefreshing = false
                )
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onToggleCompatibleFilter(enabled: Boolean) {
        _uiState.update { it.copy(showOnlyCompatible = enabled) }
    }

    fun clearFilters() {
        _uiState.update { it.copy(searchQuery = "", showOnlyCompatible = false) }
    }

    fun onModuleClicked(item: ModuleUiItem) {
        if (item.isInstalled) {
            when (val result = moduleRepository.launchModule(item.module)) {
                is ModuleLaunchResult.Launched -> Unit
                is ModuleLaunchResult.LaunchedViaGoodLock -> {
                    _events.tryEmit(
                        UiFeedbackEvent.Toast("Opened Good Lock — select ${result.moduleName} inside.")
                    )
                }
                is ModuleLaunchResult.Failed -> {
                    _events.tryEmit(UiFeedbackEvent.Toast(result.reason))
                    _events.tryEmit(UiFeedbackEvent.Snackbar(result.reason))
                }
            }
        } else {
            val url = moduleRepository.buildSmartApkMirrorUrl(
                module = item.module,
                deviceInfo = _uiState.value.deviceInfo
            )
            if (!moduleRepository.openUrl(url)) {
                _events.tryEmit(
                    UiFeedbackEvent.Snackbar("No web browser found to open APKMirror.")
                )
            }
        }
    }

    fun onShizukuActionClicked() {
        when (_uiState.value.shizukuInfo.status) {
            ShizukuStatus.NOT_INSTALLED -> {
                if (!shizukuHelper.openShizukuStoreOrWebsite()) {
                    _events.tryEmit(UiFeedbackEvent.Snackbar("Could not open Play Store for Shizuku."))
                }
            }
            ShizukuStatus.NOT_RUNNING -> {
                if (!shizukuHelper.openShizukuApp()) {
                    _events.tryEmit(UiFeedbackEvent.Snackbar("Could not launch Shizuku app."))
                }
            }
            ShizukuStatus.PERMISSION_REQUIRED -> {
                if (!shizukuHelper.requestPermission()) {
                    _events.tryEmit(
                        UiFeedbackEvent.Snackbar("Shizuku service is not active. Start Shizuku first.")
                    )
                }
            }
            ShizukuStatus.CONNECTED -> {
                refreshTweaksState()
                _events.tryEmit(UiFeedbackEvent.Snackbar("Shizuku is connected and ready."))
            }
        }
    }

    fun onAnimationScaleSelected(scale: Float) {
        if (!requireShizukuConnected()) return
        viewModelScope.launch {
            setApplying(true)
            shizukuHelper.setAnimationScale(scale)
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            tweaksState = state.tweaksState.copy(
                                animationScale = scale,
                                isApplying = false
                            )
                        )
                    }
                    val label = if (scale == 0f) "0.0x (Off)" else "${scale}x"
                    _events.emit(UiFeedbackEvent.Snackbar("Animation scales set to $label"))
                }
                .onFailure { error ->
                    setApplying(false)
                    _events.emit(
                        UiFeedbackEvent.Snackbar(error.message ?: "Failed to apply animation scale.")
                    )
                }
        }
    }

    fun onApplyRefreshRate(minHz: Float, peakHz: Float, label: String) {
        if (!requireShizukuConnected()) return
        viewModelScope.launch {
            setApplying(true)
            shizukuHelper.setRefreshRate(minHz, peakHz)
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            tweaksState = state.tweaksState.copy(
                                minRefreshRate = minHz,
                                peakRefreshRate = peakHz,
                                isApplying = false
                            )
                        )
                    }
                    _events.emit(UiFeedbackEvent.Snackbar("Refresh rate updated: $label"))
                }
                .onFailure { error ->
                    setApplying(false)
                    _events.emit(
                        UiFeedbackEvent.Snackbar(error.message ?: "Failed to update refresh rate.")
                    )
                }
        }
    }

    fun onResetRefreshRate() {
        if (!requireShizukuConnected()) return
        viewModelScope.launch {
            setApplying(true)
            shizukuHelper.resetRefreshRate()
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            tweaksState = state.tweaksState.copy(
                                minRefreshRate = null,
                                peakRefreshRate = null,
                                isApplying = false
                            )
                        )
                    }
                    _events.emit(UiFeedbackEvent.Snackbar("Refresh rate restored to Samsung default."))
                }
                .onFailure { error ->
                    setApplying(false)
                    _events.emit(
                        UiFeedbackEvent.Snackbar(error.message ?: "Failed to reset refresh rate.")
                    )
                }
        }
    }

    fun onToggleStatusBarIcon(iconKey: String, label: String, hide: Boolean) {
        if (!requireShizukuConnected()) return
        val currentHidden = _uiState.value.tweaksState.hiddenStatusIcons
        viewModelScope.launch {
            setApplying(true)
            shizukuHelper.toggleStatusBarIcon(iconKey, hide, currentHidden)
                .onSuccess { updatedSet ->
                    _uiState.update { state ->
                        state.copy(
                            tweaksState = state.tweaksState.copy(
                                hiddenStatusIcons = updatedSet,
                                isApplying = false
                            )
                        )
                    }
                    val action = if (hide) "hidden" else "visible"
                    _events.emit(UiFeedbackEvent.Snackbar("$label status icon is now $action."))
                }
                .onFailure { error ->
                    setApplying(false)
                    _events.emit(
                        UiFeedbackEvent.Snackbar(error.message ?: "Failed to update status bar icons.")
                    )
                }
        }
    }

    fun onResetAllTweaks() {
        if (!requireShizukuConnected()) return
        viewModelScope.launch {
            setApplying(true)
            shizukuHelper.resetAllTweaks()
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            tweaksState = SystemTweaksState(
                                animationScale = 1.0f,
                                minRefreshRate = null,
                                peakRefreshRate = null,
                                hiddenStatusIcons = emptySet(),
                                isApplying = false
                            )
                        )
                    }
                    _events.emit(UiFeedbackEvent.Snackbar("All system tweaks restored to defaults."))
                }
                .onFailure { error ->
                    setApplying(false)
                    _events.emit(
                        UiFeedbackEvent.Snackbar(error.message ?: "Failed to reset all tweaks.")
                    )
                }
        }
    }

    private fun refreshTweaksState() {
        viewModelScope.launch {
            val tweaks = shizukuHelper.readCurrentTweaksState()
            _uiState.update { it.copy(tweaksState = tweaks) }
        }
    }

    private fun setApplying(applying: Boolean) {
        _uiState.update { state ->
            state.copy(tweaksState = state.tweaksState.copy(isApplying = applying))
        }
    }

    private fun requireShizukuConnected(): Boolean {
        if (!_uiState.value.shizukuInfo.isReady) {
            _events.tryEmit(
                UiFeedbackEvent.Snackbar("Authorize Shizuku first to apply system tweaks.")
            )
            return false
        }
        return true
    }

    override fun onCleared() {
        super.onCleared()
        shizukuHelper.release()
    }
}
