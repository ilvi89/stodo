package ru.ilvi89.domain.model

data class User(
    val id: Int,
    val username: String,
    val passwordHash: String,
    val createdAt: String
)
