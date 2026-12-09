package com.danstudios.reelnotes.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CollectionDao {

    @Query("SELECT * FROM collections ORDER BY createdAt ASC")
    fun getAllCollections(): Flow<List<CollectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: CollectionEntity): Long

    @Query("DELETE FROM collections WHERE id = :collectionId")
    suspend fun deleteCollectionById(collectionId: Long)

    @Query("DELETE FROM note_collection_cross_ref WHERE collectionId = :collectionId")
    suspend fun deleteCrossRefsForCollection(collectionId: Long)

    @Query("DELETE FROM note_collection_cross_ref WHERE noteId = :noteId")
    suspend fun deleteCrossRefsForNote(noteId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNoteCollectionCrossRef(ref: NoteCollectionCrossRef)

    @Query("DELETE FROM note_collection_cross_ref WHERE noteId = :noteId AND collectionId = :collectionId")
    suspend fun deleteNoteCollectionCrossRef(noteId: Long, collectionId: Long)

    @Query("SELECT * FROM note_collection_cross_ref")
    fun getAllCrossRefs(): Flow<List<NoteCollectionCrossRef>>

    @Query("SELECT collectionId FROM note_collection_cross_ref WHERE noteId = :noteId")
    fun getCollectionIdsForNote(noteId: Long): Flow<List<Long>>
}
