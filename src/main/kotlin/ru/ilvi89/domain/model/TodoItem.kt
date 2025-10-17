package ru.ilvi89.domain.model

data class TodoItem(
    val id: Int,
    val listId: Int,
    val title: String,
    val description: String?,
    val completed: Boolean,
    val createdAt: String
)
