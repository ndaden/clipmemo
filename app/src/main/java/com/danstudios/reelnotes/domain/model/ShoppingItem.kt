package com.danstudios.reelnotes.domain.model

data class ShoppingItem(
    val id: Long = 0,
    val name: String,
    val amount: String? = null,
    val unit: String? = null,
    val sourceNoteId: Long? = null,
    val sourceNoteTitle: String? = null,
    val isChecked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
