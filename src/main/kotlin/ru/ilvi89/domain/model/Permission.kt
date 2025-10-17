package ru.ilvi89.domain.model

enum class AccessLevel {
    READ, WRITE
}

data class Permission(
    val id: Int,
    val listId: Int,
    val userId: Int,
    val accessLevel: AccessLevel,
    val sharedAt: String
)
