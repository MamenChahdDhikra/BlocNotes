package com.chahd.blocnotes.bloc

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chahd.blocnotes.data.repository.NoteRepository
import com.chahd.blocnotes.domain.model.Note
import com.chahd.blocnotes.domain.model.NoteCategory
import com.chahd.blocnotes.domain.model.NoteColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Editor Bloc: manages the draft state of a single note being created/edited. */
sealed interface EditorEvent {
    data class TitleChanged(val value: String) : EditorEvent
    data class ContentChanged(val value: String) : EditorEvent
    data class CategorySelected(val category: NoteCategory) : EditorEvent
    data class ColorSelected(val color: NoteColor) : EditorEvent
    data class PinToggled(val pinned: Boolean) : EditorEvent
    data object ArchivedToggled : EditorEvent
    data object Saved : EditorEvent
    data object Deleted : EditorEvent
    data object Dismissed : EditorEvent
}

data class EditorState(
    val noteId: Long = 0,
    val title: String = "",
    val content: String = "",
    val category: NoteCategory = NoteCategory.PERSONAL,
    val color: NoteColor = NoteColor.DEFAULT,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isNew: Boolean = true,
    val isSaved: Boolean = false,
    val isDeleted: Boolean = false,
    val isDismissed: Boolean = false,
    val isLoading: Boolean = false
) {
    val canSave: Boolean get() = title.isNotBlank() || content.isNotBlank()
}

object EditorReducer {
    fun reduce(state: EditorState, event: EditorEvent): EditorState = when (event) {
        is EditorEvent.TitleChanged -> state.copy(title = event.value)
        is EditorEvent.ContentChanged -> state.copy(content = event.value)
        is EditorEvent.CategorySelected -> state.copy(category = event.category)
        is EditorEvent.ColorSelected -> state.copy(color = event.color)
        is EditorEvent.PinToggled -> state.copy(isPinned = event.pinned)
        EditorEvent.ArchivedToggled -> state.copy(isArchived = !state.isArchived)
        EditorEvent.Saved -> state.copy(isSaved = true)
        EditorEvent.Deleted -> state.copy(isDeleted = true)
        EditorEvent.Dismissed -> state.copy(isDismissed = true)
    }
}

class EditorBloc(
    private val repository: NoteRepository,
    private val initialNote: Note?,
    private val scope: kotlinx.coroutines.CoroutineScope
) {
    private val _state = MutableStateFlow(
        initialNote?.let {
            EditorState(
                noteId = it.id,
                title = it.title,
                content = it.content,
                category = it.category,
                color = it.color,
                isPinned = it.isPinned,
                isArchived = it.isArchived,
                isNew = false
            )
        } ?: EditorState()
    )
    val state: StateFlow<EditorState> = _state.asStateFlow()

    fun add(event: EditorEvent) {
        scope.launch { handle(event) }
    }

    private suspend fun handle(event: EditorEvent) {
        when (event) {
            EditorEvent.Saved -> {
                val s = _state.value
                if (!s.canSave) return
                _state.value = s.copy(isLoading = true)
                repository.saveNote(
                    Note(
                        id = s.noteId,
                        title = s.title,
                        content = s.content,
                        category = s.category,
                        color = s.color,
                        isPinned = s.isPinned,
                        isArchived = s.isArchived
                    )
                )
                _state.value = EditorReducer.reduce(_state.value, EditorEvent.Saved)
                    .copy(isLoading = false)
            }
            EditorEvent.Deleted -> {
                val id = _state.value.noteId
                if (id != 0L) repository.deleteNote(id)
                _state.value = EditorReducer.reduce(_state.value, EditorEvent.Deleted)
            }
            else -> _state.value = EditorReducer.reduce(_state.value, event)
        }
    }
}

class NotesViewModel(
    private val repository: NoteRepository
) : ViewModel() {

    private val bloc = NotesBloc(repository, viewModelScope)
    val state: StateFlow<NotesState> = bloc.state

    fun onEvent(event: NotesEvent) = bloc.add(event)

    fun createEditorBloc(note: Note?): EditorBloc =
        EditorBloc(repository, note, viewModelScope)
}
