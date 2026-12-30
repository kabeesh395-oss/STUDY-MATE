package com.example.ui.viewmodel

internal data class VoicePlaybackState(
    val text: String?,
    val isPlaying: Boolean
)

internal fun nextVoicePlaybackState(
    currentText: String?,
    isPlaying: Boolean,
    requestedText: String
): VoicePlaybackState =
    if (isPlaying && currentText == requestedText) {
        VoicePlaybackState(currentText, false)
    } else {
        VoicePlaybackState(requestedText, true)
    }
