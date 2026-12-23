package com.chahd.blocnotes.di

import android.content.Context
import com.chahd.blocnotes.bloc.NotesViewModel
import com.chahd.blocnotes.data.datasource.CloudSyncDataSource
import com.chahd.blocnotes.data.datasource.FirestoreSyncDataSource
import com.chahd.blocnotes.data.local.NoteDatabase
import com.chahd.blocnotes.data.repository.NoteRepository
import com.chahd.blocnotes.data.repository.RoomNoteRepository
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Manual DI container — no reflection, no extra dependencies. */
class AppContainer(context: Context) {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database = NoteDatabase.get(context)

    /** Cloud sync is enabled only when Firebase is configured (google-services.json). */
    private val cloud: CloudSyncDataSource? =
        if (FirebaseApp.getApps(context).isNotEmpty()) FirestoreSyncDataSource() else null

    val noteRepository: NoteRepository = RoomNoteRepository(database.noteDao(), cloud)

    init {
        cloud?.let {
            appScope.launch { runCatching { noteRepository.syncFromCloud() } }
        }
    }

    fun notesViewModel() = NotesViewModel(noteRepository)
}
