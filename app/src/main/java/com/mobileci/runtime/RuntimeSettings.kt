package com.mobileci.runtime

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.runtimeStore by preferencesDataStore(
    name = "runtime_settings"
)

data class RuntimeConfig(
    val enabled: Boolean = false,
    val launcherPath: String = "",
    val rootfsPath: String = "",
    val guestWorkDir: String = "",
    val template: String = DEFAULT_TEMPLATE
) {

    companion object {
        const val DEFAULT_TEMPLATE = "{launcher} -c {cmd}"
    }
}

@Singleton
class RuntimeSettings @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val keyEnabled = booleanPreferencesKey("enabled")
    private val keyLauncher = stringPreferencesKey("launcher_path")
    private val keyRootfs = stringPreferencesKey("rootfs_path")
    private val keyGuestDir = stringPreferencesKey("guest_work_dir")
    private val keyTemplate = stringPreferencesKey("template")

    val config: Flow<RuntimeConfig> = context.runtimeStore.data.map { prefs ->
        RuntimeConfig(
            enabled = prefs[keyEnabled] ?: false,
            launcherPath = prefs[keyLauncher] ?: "",
            rootfsPath = prefs[keyRootfs] ?: "",
            guestWorkDir = prefs[keyGuestDir] ?: "",
            template = prefs[keyTemplate] ?: RuntimeConfig.DEFAULT_TEMPLATE
        )
    }

    suspend fun current(): RuntimeConfig = config.first()

    suspend fun save(value: RuntimeConfig) {
        context.runtimeStore.edit { prefs ->
            prefs[keyEnabled] = value.enabled
            prefs[keyLauncher] = value.launcherPath.trim()
            prefs[keyRootfs] = value.rootfsPath.trim()
            prefs[keyGuestDir] = value.guestWorkDir.trim()
            prefs[keyTemplate] = value.template.trim()
        }
    }
}