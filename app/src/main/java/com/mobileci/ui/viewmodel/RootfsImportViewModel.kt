package com.mobileci.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import com.mobileci.runtime.ImportState
import com.mobileci.runtime.RootfsImporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class RootfsImportViewModel @Inject constructor(
    private val importer: RootfsImporter
) : ViewModel() {

    val state: StateFlow<ImportState> = importer.state

    fun importRootfs(uri: Uri) = importer.importRootfs(uri)

    fun importLauncher(uri: Uri) = importer.importLauncher(uri)
}