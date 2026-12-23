package ir.ac.kut.farnama.domain

import kotlinx.coroutines.flow.Flow

internal interface RequestStore {
    val pendingCount: Flow<Int>
    val requests: Flow<List<EventRequest>>
    suspend fun saveDraft(request: EventRequest, editing: Boolean)
    suspend fun confirm(id: String, confirmation: RequestConfirmation)
    suspend fun delete(id: String)
}

internal interface DraftPosters {
    suspend fun stage(uri: String): String
    suspend fun discard(name: String)
}

internal interface MessageStore {
    val messages: Flow<List<Message>>
    val unreadCount: Flow<Int>
    suspend fun queue(id: String, contact: String, subject: String, body: String)
    suspend fun markRead(id: String)
    suspend fun cancel(id: String)
}

internal data class AppearanceSettings(
    val dark: Boolean? = null,
    val accentName: String? = null,
    val fontName: String? = null,
    val textPercent: Int = 100
)

internal interface AppearanceStore {
    fun read(): AppearanceSettings
    fun save(settings: AppearanceSettings)
}
