package com.chahd.blocnotes.bloc

import com.chahd.blocnotes.data.repository.NoteRepository
import com.chahd.blocnotes.domain.model.Note
import com.chahd.blocnotes.domain.model.NoteCategory
import com.chahd.blocnotes.domain.model.NoteColor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotesBlocTest {

    private class FakeNoteRepository : NoteRepository {
        private val flow = MutableStateFlow<List<Note>>(emptyList())
        val deletedIds = mutableListOf<Long>()
        val savedNotes = mutableListOf<Note>()

        override fun observeNotes(): Flow<List<Note>> = flow
        override suspend fun getNote(id: Long): Note? = flow.value.firstOrNull { it.id == id }
        override suspend fun saveNote(note: Note): Long {
            savedNotes += note
            return note.id
        }
        override suspend fun deleteNote(id: Long) {
            deletedIds += id
            flow.value = flow.value.filterNot { it.id == id }
        }
        override suspend fun syncFromCloud() {}
        fun emit(notes: List<Note>) { flow.value = notes }
    }

    private fun note(
        id: Long,
        title: String = "t$id",
        content: String = "c$id",
        category: NoteCategory = NoteCategory.PERSONAL,
        pinned: Boolean = false,
        archived: Boolean = false,
        updatedAt: Long = id
    ) = Note(
        id = id, title = title, content = content, category = category,
        color = NoteColor.DEFAULT, isPinned = pinned, isArchived = archived,
        createdAt = id, updatedAt = updatedAt
    )

    // ---------- pure reducer tests ----------

    @Test
    fun `query change filters by title and content`() {
        val notes = listOf(
            note(1, title = "Groceries", content = "buy milk"),
            note(2, title = "Meeting", content = "discuss roadmap")
        )
        val filtered = filterNotes(notes, "milk", null, showArchived = false)
        assertEquals(listOf(1L), filtered.map { it.id })
    }

    @Test
    fun `category filter and archived separation`() {
        val notes = listOf(
            note(1, category = NoteCategory.WORK),
            note(2, category = NoteCategory.STUDY),
            note(3, category = NoteCategory.WORK, archived = true)
        )
        val work = filterNotes(notes, "", NoteCategory.WORK, showArchived = false)
        assertEquals(listOf(1L), work.map { it.id })
        val archived = filterNotes(notes, "", null, showArchived = true)
        assertEquals(listOf(3L), archived.map { it.id })
    }

    @Test
    fun `pinned notes sort first then by updatedAt`() {
        val notes = listOf(
            note(1, updatedAt = 10),
            note(2, pinned = true, updatedAt = 5),
            note(3, updatedAt = 20)
        )
        val sorted = filterNotes(notes, "", null, showArchived = false)
        assertEquals(listOf(2L, 3L, 1L), sorted.map { it.id })
    }

    @Test
    fun `reducer updates query and category`() {
        val s0 = NotesState()
        val s1 = NotesReducer.reduce(s0, NotesEvent.QueryChanged("hello"))
        assertEquals("hello", s1.query)
        val s2 = NotesReducer.reduce(s1, NotesEvent.CategorySelected(NoteCategory.IDEAS))
        assertEquals(NoteCategory.IDEAS, s2.selectedCategory)
    }

    // ---------- bloc integration tests ----------

    @Test
    fun `bloc emits notes from repository`() = runTest {
        val repo = FakeNoteRepository()
        val scope = CoroutineScope(coroutineContext + Job())
        val bloc = NotesBloc(repo, scope)
        repo.emit(listOf(note(1, title = "Alpha"), note(2, title = "Beta")))
        advanceUntilIdle()

        assertEquals(2, bloc.state.value.visibleNotes.size)
        assertEquals(false, bloc.state.value.isLoading)
        scope.cancel()
    }

    @Test
    fun `pin toggle persists through repository`() = runTest {
        val repo = FakeNoteRepository()
        repo.emit(listOf(note(7)))
        val scope = CoroutineScope(coroutineContext + Job())
        val bloc = NotesBloc(repo, scope)
        advanceUntilIdle()

        bloc.add(NotesEvent.PinToggled(noteId = 7, pinned = true))
        advanceUntilIdle()

        assertTrue(repo.savedNotes.any { it.id == 7L && it.isPinned })
        scope.cancel()
    }

    @Test
    fun `delete event removes note`() = runTest {
        val repo = FakeNoteRepository()
        repo.emit(listOf(note(3)))
        val scope = CoroutineScope(coroutineContext + Job())
        val bloc = NotesBloc(repo, scope)
        advanceUntilIdle()

        bloc.add(NotesEvent.NoteDeleted(3))
        advanceUntilIdle()

        assertEquals(listOf(3L), repo.deletedIds)
        assertTrue(bloc.state.value.visibleNotes.isEmpty())
        scope.cancel()
    }
}
