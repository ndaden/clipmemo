package com.danstudios.reelnotes.domain.model

data class NoteCollection(
    val id: Long = 0,
    val name: String,
    val emoji: String = "📁",
    val createdAt: Long = System.currentTimeMillis()
)
