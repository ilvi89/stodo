package ru.ilvi89.presentation.dto.todo

import kotlinx.serialization.Serializable

@Serializable
data class TodoListResponse(
    val id: Int,
    val title: String,
    val ownerId: Int,
    val createdAt: String,
    val updatedAt: String
)
