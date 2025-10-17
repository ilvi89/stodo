package ru.ilvi89.domain.model

data class RefreshToken(
    val id: Int,
    val userId: Int,
    val token: String,
    val expiresAt: String,
    val createdAt: String
)
