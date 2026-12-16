package com.pavlovus.gains.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The study code and consent time. A code like "P4", never a name. */
class ParticipantStore(context: Context) {

    private val prefs = context.getSharedPreferences("participant", Context.MODE_PRIVATE)
    private val _participantId = MutableStateFlow(prefs.getString(KEY_ID, null))
    val participantId: StateFlow<String?> = _participantId.asStateFlow()

    val consentedAtMillis: Long? get() = prefs.getLong(KEY_CONSENT, 0L).takeIf { it > 0 }

    fun consent(participantId: String, atMillis: Long) {
        prefs.edit {
            putString(KEY_ID, participantId)
            putLong(KEY_CONSENT, atMillis)
        }
        _participantId.value = participantId
    }

    private companion object {
        const val KEY_ID = "id"
        const val KEY_CONSENT = "consented_at"
    }
}
