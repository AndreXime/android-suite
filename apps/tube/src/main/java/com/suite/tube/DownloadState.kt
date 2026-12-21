package com.suite.tube

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

sealed interface DownloadUiState {
    data object Idle : DownloadUiState
    data class Running(
        val title: String,
        val progress: Float,
        val line: String,
        val url: String = "",
        val paused: Boolean = false,
        val direct: Boolean = false,
    ) : DownloadUiState
    data class Done(val title: String, val uri: Uri?) : DownloadUiState
    data class Failed(val message: String) : DownloadUiState
}

object DownloadSession {
    private val mutableState = MutableStateFlow<DownloadUiState>(DownloadUiState.Idle)
    val state: StateFlow<DownloadUiState> = mutableState

    fun update(next: DownloadUiState) {
        mutableState.value = next
    }
}
