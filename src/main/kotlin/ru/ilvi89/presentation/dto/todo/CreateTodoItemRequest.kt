package ru.ilvi89.presentation.dto.todo

import kotlinx.serialization.Serializable

@Serializable
data class CreateTodoItemRequest(
    val title: String,
    val description: String? = null
)
