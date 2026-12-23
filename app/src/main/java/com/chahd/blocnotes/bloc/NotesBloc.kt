package com.chahd.blocnotes.bloc

import com.chahd.blocnotes.data.repository.NoteRepository
import com.chahd.blocnotes.domain.model.Note
import com.chahd.blocnotes.domain.model.NoteCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Unidirectional data-flow Bloc for the notes list.
 * Events go in through [add], the Bloc reduces them into [NotesState],
 * and the UI only renders state — never mutates data directly.
 */
sealed interface NotesEvent {
    data class QueryChanged(val query: String) : NotesEvent
    data class CategorySelected(val category: NoteCategory?) : NotesEvent
    data object ArchiveFilterToggled : NotesEvent
    data class PinToggled(val noteId: Long, val pinned: Boolean) : NotesEvent
    data class NoteDeleted(val noteId: Long) : NotesEvent
    data object Refreshed : NotesEvent
}

data class NotesState(
    val allNotes: List<Note> = emptyList(),
    val query: String = "",
    val selectedCategory: NoteCategory? = null,
    val showArchived: Boolean = false,
    val isLoading: Boolean = true
) {
    val visibleNotes: List<Note>
        get() = filterNotes(allNotes, query, selectedCategory, showArchived)

    val activeCount: Int get() = allNotes.count { !it.isArchived }
    val archivedCount: Int get() = allNotes.count { it.isArchived }
}

object NotesReducer {
    fun reduce(state: NotesState, event: NotesEvent): NotesState = when (event) {
        is NotesEvent.QueryChanged -> state.copy(query = event.query)
        is NotesEvent.CategorySelected -> state.copy(selectedCategory = event.category)
        NotesEvent.ArchiveFilterToggled -> state.copy(showArchived = !state.showArchived)
        NotesEvent.Refreshed -> state.copy(isLoading = true)
        is NotesEvent.PinToggled, is NotesEvent.NoteDeleted -> state
    }
}

fun filterNotes(
    notes: List<Note>,
    query: String,
    category: NoteCategory?,
    showArchived: Boolean
): List<Note> {
    val q = query.trim().lowercase()
    return notes
        .filter { it.isArchived == showArchived }
        .filter { category == null || it.category == category }
        .filter {
            q.isEmpty() ||
                it.title.lowercase().contains(q) ||
                it.content.lowercase().contains(q)
        }
        .sortedWith(
            compareByDescending<Note> { it.isPinned }
                .thenByDescending { it.updatedAt }
        )
}

class NotesBloc(
    private val repository: NoteRepository,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow(NotesState())
    val state: StateFlow<NotesState> = _state.asStateFlow()

    private val events = Channel<NotesEvent>(Channel.UNLIMITED)

    init {
        scope.launch {
            repository.observeNotes().collect { notes ->
                _state.value = _state.value.copy(allNotes = notes, isLoading = false)
            }
        }
        scope.launch {
            for (event in events) handle(event)
        }
    }

    fun add(event: NotesEvent) {
        events.trySend(event)
    }

    private suspend fun handle(event: NotesEvent) {
        when (event) {
            is NotesEvent.PinToggled -> {
                val note = _state.value.allNotes.firstOrNull { it.id == event.noteId } ?: return
                repository.saveNote(note.copy(isPinned = event.pinned))
            }
            is NotesEvent.NoteDeleted -> repository.deleteNote(event.noteId)
            else -> _state.value = NotesReducer.reduce(_state.value, event)
        }
    }
}
