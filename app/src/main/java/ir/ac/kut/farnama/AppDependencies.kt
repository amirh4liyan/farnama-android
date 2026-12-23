package ir.ac.kut.farnama

import android.app.Application
import android.content.Context
import ir.ac.kut.farnama.data.*
import ir.ac.kut.farnama.domain.AppearanceStore
import ir.ac.kut.farnama.domain.MessageStore
import ir.ac.kut.farnama.domain.RequestStore

internal class AppDependencies(app: Application) {
    private val database = RequestDatabase.get(app)
    val appearance: AppearanceStore = AppearanceRepository(
        app.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    )
    val posters = PosterFiles(app)
    val requests: RequestStore = RequestRepository(database, posters)
    val messages: MessageStore = MessageRepository(database.messages())
}
