package com.chahd.blocnotes.data.repository

import com.chahd.blocnotes.data.datasource.CloudSyncDataSource
import com.chahd.blocnotes.data.local.NoteDao
import com.chahd.blocnotes.data.local.NoteEntity
import com.chahd.blocnotes.domain.model.Note
import com.chahd.blocnotes.domain.model.NoteCategory
import com.chahd.blocnotes.domain.model.NoteColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface NoteRepository {
    fun observeNotes(): Flow<List<Note>>
    suspend fun getNote(id: Long): Note?
    suspend fun saveNote(note: Note): Long
    suspend fun deleteNote(id: Long)
    suspend fun syncFromCloud()
}

class RoomNoteRepository(
    private val dao: NoteDao,
    private val cloud: CloudSyncDataSource? = null
) : NoteRepository {

    override fun observeNotes(): Flow<List<Note>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getNote(id: Long): Note? = dao.getById(id)?.toDomain()

    override suspend fun saveNote(note: Note): Long {
        val now = System.currentTimeMillis()
        val entity = NoteEntity(
            id = note.id,
            title = note.title.trim(),
            content = note.content,
            category = note.category.label,
            color = note.color.name,
            isPinned = note.isPinned,
            isArchived = note.isArchived,
            createdAt = if (note.id == 0L) now else note.createdAt,
            updatedAt = now
        )
        val id = dao.upsert(entity)
        val saved = note.copy(
            id = id,
            title = entity.title,
            createdAt = entity.createdAt,
            updatedAt = now
        )
        cloud?.let { runCatching { it.push(saved) } }
        return id
    }

    override suspend fun deleteNote(id: Long) {
        dao.deleteById(id)
        cloud?.let { runCatching { it.deleteRemote(id) } }
    }

    /** Pulls remote notes and merges them into Room (last-write-wins by updatedAt). */
    override suspend fun syncFromCloud() {
        val remote = cloud?.pullAll() ?: return
        remote.forEach { remoteNote ->
            val local = dao.getById(remoteNote.id)?.toDomain()
            if (local == null || remoteNote.updatedAt > local.updatedAt) {
                dao.upsert(remoteNote.toEntity())
            }
        }
    }

    private fun Note.toEntity() = NoteEntity(
        id = id,
        title = title.trim(),
        content = content,
        category = category.label,
        color = color.name,
        isPinned = isPinned,
        isArchived = isArchived,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

private fun NoteEntity.toDomain() = Note(
    id = id,
    title = title,
    content = content,
    category = NoteCategory.fromLabel(category),
    color = runCatching { NoteColor.valueOf(color) }.getOrDefault(NoteColor.DEFAULT),
    isPinned = isPinned,
    isArchived = isArchived,
    createdAt = createdAt,
    updatedAt = updatedAt
)
