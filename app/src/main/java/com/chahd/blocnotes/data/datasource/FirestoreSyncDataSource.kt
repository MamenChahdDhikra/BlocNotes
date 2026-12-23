package com.chahd.blocnotes.data.datasource

import com.chahd.blocnotes.domain.model.Note
import com.chahd.blocnotes.domain.model.NoteCategory
import com.chahd.blocnotes.domain.model.NoteColor
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

data class FirestoreNote(
    val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val category: String = NoteCategory.PERSONAL.label,
    val color: String = NoteColor.DEFAULT.name,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: Long = 0,
    val updatedAt: Long = 0
) {
    fun toDomain() = Note(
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

    companion object {
        fun from(note: Note) = FirestoreNote(
            id = note.id,
            title = note.title,
            content = note.content,
            category = note.category.label,
            color = note.color.name,
            isPinned = note.isPinned,
            isArchived = note.isArchived,
            createdAt = note.createdAt,
            updatedAt = note.updatedAt
        )
    }
}

/** Firebase Firestore implementation of the cloud sync contract. */
class FirestoreSyncDataSource(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : CloudSyncDataSource {

    private val collection get() = db.collection("notes")

    override suspend fun push(note: Note) {
        collection.document(note.id.toString())
            .set(FirestoreNote.from(note))
            .await()
    }

    override suspend fun pullAll(): List<Note> =
        collection.get().await()
            .toObjects(FirestoreNote::class.java)
            .map { it.toDomain() }

    override suspend fun deleteRemote(id: Long) {
        collection.document(id.toString()).delete().await()
    }
}
