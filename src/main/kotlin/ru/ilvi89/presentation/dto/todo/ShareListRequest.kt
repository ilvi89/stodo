package ru.ilvi89.presentation.dto.todo

import kotlinx.serialization.Serializable

@Serializable
data class ShareListRequest(
    val userId: Int,
    val accessLevel: String // "READ" or "WRITE"
)
