package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.model.CaptionConfig
import com.example.model.DefaultPresets
import com.example.model.PresetConfig
import com.example.model.PresetSyncState
import com.example.model.StylingCategory
import com.example.service.PresetStore
import com.example.service.SystemCaptionBridge
import com.example.ui.components.PreviewBackdrop
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CaptionViewModel(application: Application) : AndroidViewModel(application) {

  private val appContext = getApplication<Application>()
  private fun text(resId: Int): String = appContext.getString(resId)
  private fun text(resId: Int, vararg args: Any): String = appContext.getString(resId, *args)

  private val bridge = SystemCaptionBridge(application)
  private val presetStore = PresetStore(application)

  private val _systemConfig = MutableStateFlow(bridge.readSystemConfig())
  val systemConfig: StateFlow<CaptionConfig> = _systemConfig.asStateFlow()

  // Initialize custom config initially from system, or provide slightly more compact 0.75x if system is 1.0
  private val _customConfig = MutableStateFlow(
    bridge.readSystemConfig().let { sys ->
      if (sys.fontScale == 1.0f) sys.copy(fontScale = 0.75f) else sys
    }
  )
  val customConfig: StateFlow<CaptionConfig> = _customConfig.asStateFlow()

  private val _hasWritePermission = MutableStateFlow(bridge.hasWriteSecureSettingsPermission())
  val hasWritePermission: StateFlow<Boolean> = _hasWritePermission.asStateFlow()

  val adbCommand: String = bridge.getAdbCommand()

  private val _previewText = MutableStateFlow("字幕呈现效果示例")
  val previewText: StateFlow<String> = _previewText.asStateFlow()

  private val _selectedBackdrop = MutableStateFlow(PreviewBackdrop.BEACH_SUNSET)
  val selectedBackdrop: StateFlow<PreviewBackdrop> = _selectedBackdrop.asStateFlow()

  private val _isFullscreen = MutableStateFlow(false)
  val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

  private val _activeCategory = MutableStateFlow(StylingCategory.LAYOUT)
  val activeCategory: StateFlow<StylingCategory> = _activeCategory.asStateFlow()

  private val _userPresets = MutableStateFlow(presetStore.loadUserPresets())
  val userPresets: StateFlow<List<PresetConfig>> = _userPresets.asStateFlow()

  private val _activePresetId = MutableStateFlow<String?>(null)
  val activePresetId: StateFlow<String?> = _activePresetId.asStateFlow()

  private val _presetSyncState = MutableStateFlow(PresetSyncState.UNSAVED)
  val presetSyncState: StateFlow<PresetSyncState> = _presetSyncState.asStateFlow()

  // Preset the current style was last loaded from or saved as; used to distinguish
  // "modified from a preset" vs "never saved as a preset".
  private var basePresetId: String? = null

  private val _uiEvents = MutableSharedFlow<String>()
  val uiEvents: SharedFlow<String> = _uiEvents.asSharedFlow()

  init {
    // Observe system caption setting changes in real time
    viewModelScope.launch {
      bridge.observeSystemChanges().collect { updatedSystem ->
        _systemConfig.value = updatedSystem
      }
    }
    refreshPresetState()
  }

  private fun refreshPresetState() {
    val config = _customConfig.value
    val allPresets = _userPresets.value + DefaultPresets.list
    val base = basePresetId
    val matching = allPresets.firstOrNull { it.id == base && it.config == config }
      ?: allPresets.firstOrNull { it.config == config }
    _activePresetId.value = matching?.id
    _presetSyncState.value = when {
      matching != null -> PresetSyncState.SAVED
      base != null && allPresets.any { it.id == base } -> PresetSyncState.MODIFIED
      else -> PresetSyncState.UNSAVED
    }
  }

  fun updateCustomConfig(transform: (CaptionConfig) -> CaptionConfig) {
    _customConfig.value = transform(_customConfig.value)
    refreshPresetState()
  }

  fun setCategory(category: StylingCategory) {
    _activeCategory.value = category
  }

  fun setPreviewText(text: String) {
    _previewText.value = text
  }

  fun setSelectedBackdrop(backdrop: PreviewBackdrop) {
    _selectedBackdrop.value = backdrop
  }

  fun toggleFullscreen() {
    _isFullscreen.value = !_isFullscreen.value
  }

  fun setFullscreen(fullscreen: Boolean) {
    _isFullscreen.value = fullscreen
  }

  fun syncFromSystem() {
    val currentSystem = bridge.readSystemConfig()
    _systemConfig.value = currentSystem
    _customConfig.value = currentSystem
    basePresetId = null
    refreshPresetState()
    viewModelScope.launch {
      _uiEvents.emit(text(R.string.msg_synced_from_os))
    }
  }

  fun refreshPermission() {
    val granted = bridge.hasWriteSecureSettingsPermission()
    _hasWritePermission.value = granted
    viewModelScope.launch {
      if (granted) {
        _uiEvents.emit(text(R.string.msg_permission_granted))
      } else {
        _uiEvents.emit(text(R.string.msg_permission_not_granted))
      }
    }
  }

  fun applyToSystem() {
    val result = bridge.applyToSystem(_customConfig.value)
    viewModelScope.launch {
      if (result.isSuccess) {
        _uiEvents.emit(result.getOrDefault(text(R.string.msg_applied_success)))
        _systemConfig.value = bridge.readSystemConfig()
      } else {
        _uiEvents.emit(text(R.string.msg_failed, result.exceptionOrNull()?.message.orEmpty()))
      }
    }
  }

  fun openSystemSettings() {
    val opened = bridge.openSystemCaptionSettings()
    if (!opened) {
      viewModelScope.launch {
        _uiEvents.emit(text(R.string.msg_open_settings_failed))
      }
    }
  }

  fun applyPreset(preset: PresetConfig) {
    _customConfig.value = preset.config
    basePresetId = preset.id
    refreshPresetState()
    viewModelScope.launch {
      _uiEvents.emit(text(R.string.preset_applied, preset.displayName(appContext)))
    }
  }

  fun savePreset(name: String, config: CaptionConfig) {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) {
      viewModelScope.launch {
        _uiEvents.emit(text(R.string.preset_name_blank))
      }
      return
    }
    val newPreset = PresetConfig(
      id = "custom_${System.currentTimeMillis()}",
      name = trimmed,
      description = text(R.string.preset_custom_description, String.format("%.2f", config.fontScale)),
      config = config
    )
    _userPresets.value = _userPresets.value + newPreset
    presetStore.saveUserPresets(_userPresets.value)
    basePresetId = newPreset.id
    refreshPresetState()
    viewModelScope.launch {
      _uiEvents.emit(text(R.string.preset_saved, newPreset.name))
    }
  }

  fun deletePreset(preset: PresetConfig) {
    _userPresets.value = _userPresets.value.filterNot { it.id == preset.id }
    presetStore.saveUserPresets(_userPresets.value)
    if (basePresetId == preset.id) {
      basePresetId = null
    }
    refreshPresetState()
    viewModelScope.launch {
      _uiEvents.emit(text(R.string.preset_deleted, preset.displayName(appContext)))
    }
  }
}
