package com.pavlovus.gains.data

import com.pavlovus.gains.domain.Surface
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Records what happened and when, for the field test. Nothing here leaves the phone unless the
 * participant shares the export themselves.
 */
class EventLogger(
    private val dao: EventDao,
    private val scope: CoroutineScope,
    private val isLocked: () -> Boolean,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun log(type: String, surface: Surface? = null, detail: String? = null, workoutStartedAtMillis: Long? = null) {
        val event = EventEntity(
            atMillis = clock(),
            type = type,
            surface = surface,
            locked = isLocked(),
            detail = detail,
            workoutStartedAtMillis = workoutStartedAtMillis,
        )
        scope.launch { dao.insert(event) }
    }
}
