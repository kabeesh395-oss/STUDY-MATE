package com.example.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Test

class VoicePlaybackStateTest {
    @Test
    fun selectingAnotherReplyStartsItAndSelectingTheSameReplyStopsIt() {
        val first = nextVoicePlaybackState(null, false, "First answer")
        assertEquals(VoicePlaybackState("First answer", true), first)

        val second = nextVoicePlaybackState(first.text, first.isPlaying, "Second answer")
        assertEquals(VoicePlaybackState("Second answer", true), second)

        val stopped = nextVoicePlaybackState(second.text, second.isPlaying, "Second answer")
        assertEquals(VoicePlaybackState("Second answer", false), stopped)
    }
}
