package ru.ilvi89.presentation.dto.todo

import kotlinx.serialization.Serializable

@Serializable
data class CreateTodoListRequest(
    val title: String
)
