package com.example

import androidx.lifecycle.ViewModelProvider
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.StudySessionViewModel
import com.example.ui.viewmodel.StudyViewModel

/** Exercise the very same owner-bound model MainActivity displays, never a second guest model. */
internal fun MainActivity.activeDeviceStudyModelForTest(): StudyViewModel {
    val provider = ViewModelProvider(this)
    val owner = provider[AuthViewModel::class.java].storageOwnerUid.value
    check(owner == null) { "Synthetic journey tests require the device-only workspace." }
    return provider[StudySessionViewModel::class.java].model(application, owner)
}
