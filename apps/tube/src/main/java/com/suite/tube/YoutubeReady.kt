package com.suite.tube

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object YoutubeReady {
    private val mutableReady = MutableStateFlow(false)
    private val mutableError = MutableStateFlow<String?>(null)
    val ready: StateFlow<Boolean> = mutableReady
    val error: StateFlow<String?> = mutableError

    fun markReady() {
        mutableReady.value = true
    }

    fun markFailed(message: String?) {
        mutableError.value = message
        mutableReady.value = true
    }
}
