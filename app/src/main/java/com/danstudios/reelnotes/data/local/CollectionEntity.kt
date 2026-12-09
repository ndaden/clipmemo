package com.danstudios.reelnotes.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.danstudios.reelnotes.domain.model.NoteCollection

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val emoji: String = "📁",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "note_collection_cross_ref",
    primaryKeys = ["noteId", "collectionId"],
    indices = [Index(value = ["collectionId"])]
)
data class NoteCollectionCrossRef(
    val noteId: Long,
    val collectionId: Long
)

fun NoteCollection.toEntity(): CollectionEntity = CollectionEntity(
    id = id,
    name = name,
    emoji = emoji,
    createdAt = createdAt
)

fun CollectionEntity.toDomainModel(): NoteCollection = NoteCollection(
    id = id,
    name = name,
    emoji = emoji,
    createdAt = createdAt
)
