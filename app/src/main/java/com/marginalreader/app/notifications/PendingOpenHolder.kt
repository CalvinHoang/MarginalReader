package com.marginalreader.app.notifications

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** What a tapped notification asked the app to open. */
data class PendingOpen(val type: String, val url: String)

/**
 * Hands a notification tap's target from MainActivity's intent to the nav
 * graph. The graph consumes the value so process restarts don't re-navigate.
 */
@Singleton
class PendingOpenHolder @Inject constructor() {
    private val _pending = MutableStateFlow<PendingOpen?>(null)
    val pending: StateFlow<PendingOpen?> = _pending.asStateFlow()

    fun set(open: PendingOpen) {
        _pending.value = open
    }

    fun consume(): PendingOpen? = _pending.value.also { _pending.value = null }
}
