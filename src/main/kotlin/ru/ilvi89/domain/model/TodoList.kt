package ru.ilvi89.domain.model

data class TodoList(
    val id: Int,
    val title: String,
    val ownerId: Int,
    val createdAt: String,
    val updatedAt: String
)
