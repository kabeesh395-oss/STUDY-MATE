package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore

/** Retain the active study model across rotation, cancel its jobs when the account changes. */
class StudySessionViewModel : ViewModel() {
    private var store = ViewModelStore()
    private var ownerUid: String? = null
    private var initialized = false

    fun model(application: Application, uid: String?): StudyViewModel {
        if (!initialized || ownerUid != uid) {
            store.clear()
            store = ViewModelStore()
            ownerUid = uid
            initialized = true
        }
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass == StudyViewModel::class.java)
                return StudyViewModel(application, uid) as T
            }
        }
        return ViewModelProvider(store, factory)[StudyViewModel::class.java]
    }

    override fun onCleared() {
        store.clear()
        super.onCleared()
    }
}
