package com.mobileci.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mobileci.runtime.RootfsCommandBuilder
import com.mobileci.runtime.RuntimeConfig
import com.mobileci.runtime.RuntimeSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RuntimeSettingsViewModel @Inject constructor(
    private val settings: RuntimeSettings,
    private val builder: RootfsCommandBuilder
) : ViewModel() {

    val config: StateFlow<RuntimeConfig?> = settings.config.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        null
    )

    fun save(value: RuntimeConfig, onResult: (String) -> Unit) {
        viewModelScope.launch {
            settings.save(value)

            val error = if (value.enabled) builder.validate(value) else null

            if (error == null) {
                onResult("Runtime settings saved")
            } else {
                onResult("Saved, but: $error")
            }
        }
    }
}