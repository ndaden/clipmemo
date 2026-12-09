package com.danstudios.reelnotes.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.danstudios.reelnotes.domain.model.ShoppingItem

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val amount: String? = null,
    val unit: String? = null,
    val sourceNoteId: Long? = null,
    val sourceNoteTitle: String? = null,
    val isChecked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

fun ShoppingItem.toEntity(): ShoppingItemEntity = ShoppingItemEntity(
    id = id,
    name = name,
    amount = amount,
    unit = unit,
    sourceNoteId = sourceNoteId,
    sourceNoteTitle = sourceNoteTitle,
    isChecked = isChecked,
    createdAt = createdAt
)

fun ShoppingItemEntity.toDomainModel(): ShoppingItem = ShoppingItem(
    id = id,
    name = name,
    amount = amount,
    unit = unit,
    sourceNoteId = sourceNoteId,
    sourceNoteTitle = sourceNoteTitle,
    isChecked = isChecked,
    createdAt = createdAt
)
