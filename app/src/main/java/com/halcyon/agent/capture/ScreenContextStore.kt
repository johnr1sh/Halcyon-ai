package com.halcyon.agent.capture

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** In-memory only. The latest frame is attached to a model request only after the user presses Send. */
object ScreenContextStore {
    private val _latestJpeg = MutableStateFlow<ByteArray?>(null)
    val latestJpeg: StateFlow<ByteArray?> = _latestJpeg.asStateFlow()

    private val _isSharing = MutableStateFlow(false)
    val isSharing: StateFlow<Boolean> = _isSharing.asStateFlow()

    fun update(bytes: ByteArray) { _latestJpeg.value = bytes }
    fun setSharing(value: Boolean) { _isSharing.value = value }
    fun clear() {
        _latestJpeg.value = null
        _isSharing.value = false
    }
}
