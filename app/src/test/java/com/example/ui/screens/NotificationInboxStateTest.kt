package com.example.ui.screens

import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationInboxStateTest {
    @Test
    fun doesNotInventNotificationHistoryWithoutPersistedEvents() {
        assertTrue(availableNotifications().isEmpty())
    }
}
