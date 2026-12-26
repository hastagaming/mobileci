package com.mobileci.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mobileci.runtime.RuntimeConfig
import com.mobileci.runtime.RuntimeSettings
import com.mobileci.runtime.TerminalSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class TerminalViewModel @Inject constructor(
    private val session: TerminalSession,
    runtimeSettings: RuntimeSettings
) : ViewModel() {

    val output: StateFlow<List<String>> = session.output

    val running: StateFlow<Boolean> = session.running

    val config: StateFlow<RuntimeConfig> = runtimeSettings.config.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        RuntimeConfig()
    )

    init {
        session.start()
    }

    fun start() = session.start()

    fun stop() = session.stop()

    fun clear() = session.clear()

    fun send(line: String) {
        if (line.isNotBlank()) {
            session.send(line)
        }
    }
}