package ru.ilvi89.presentation.dto.auth

import kotlinx.serialization.Serializable

@Serializable
data class RefreshResponse(
    val accessToken: String
)
