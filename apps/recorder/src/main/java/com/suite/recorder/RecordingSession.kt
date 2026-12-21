package com.suite.recorder

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class RecordingUi {
    data object Idle : RecordingUi()
    data class Active(
        val title: String,
        val startedAt: Long,
        val elapsedMs: Long,
        val paused: Boolean,
    ) : RecordingUi()
    data class Failed(val message: String) : RecordingUi()
}

object RecordingSession {
    private val mutable = MutableStateFlow<RecordingUi>(RecordingUi.Idle)
    val state = mutable.asStateFlow()

    fun update(next: RecordingUi) {
        mutable.value = next
    }
}
