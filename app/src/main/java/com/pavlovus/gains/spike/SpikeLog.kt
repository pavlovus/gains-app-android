package com.pavlovus.gains.spike

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Where a tap came from: the custom card, the standard action buttons, or the app screen. */
enum class Surface { CARD, ACTION_BUTTON, APP, SYSTEM }

data class SpikeEvent(val atMillis: Long, val surface: Surface, val what: String, val locked: Boolean)

/**
 * In-memory store shared by the service and the screen. The spike only has to survive one
 * test run, so nothing is persisted; the full app moves this to Room.
 */
object SpikeLog {
    private val _workout = MutableStateFlow<SpikeWorkout?>(null)
    val workout: StateFlow<SpikeWorkout?> = _workout.asStateFlow()

    private val _events = MutableStateFlow<List<SpikeEvent>>(emptyList())
    val events: StateFlow<List<SpikeEvent>> = _events.asStateFlow()

    fun start() {
        _workout.value = SpikeWorkout()
    }

    fun apply(action: SpikeAction): SpikeWorkout? {
        _workout.update { it?.reduce(action) }
        return _workout.value
    }

    fun end() {
        _workout.value = null
    }

    fun record(surface: Surface, what: String, locked: Boolean) {
        _events.update { it + SpikeEvent(System.currentTimeMillis(), surface, what, locked) }
    }
}
