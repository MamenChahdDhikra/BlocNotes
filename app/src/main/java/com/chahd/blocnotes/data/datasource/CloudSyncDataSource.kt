package com.chahd.blocnotes.data.datasource

/**
 * Cloud sync contract. Implement this interface (e.g. Firebase Firestore,
 * Supabase, or your own REST backend) and wire it into the repository to
 * enable cross-device sync. The app is offline-first: Room is the source of
 * truth and this layer pushes/pulls changes in the background.
 */
interface CloudSyncDataSource {
    suspend fun push(note: com.chahd.blocnotes.domain.model.Note)
    suspend fun pullAll(): List<com.chahd.blocnotes.domain.model.Note>
    suspend fun deleteRemote(id: Long)
}
