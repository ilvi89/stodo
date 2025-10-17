package ru.ilvi89.presentation.dto.todo

import kotlinx.serialization.Serializable

@Serializable
data class TodoItemResponse(
    val id: Int,
    val listId: Int,
    val title: String,
    val description: String?,
    val completed: Boolean,
    val createdAt: String
)
