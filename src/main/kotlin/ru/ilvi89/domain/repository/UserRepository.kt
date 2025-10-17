package ru.ilvi89.domain.repository

import ru.ilvi89.domain.model.User

interface UserRepository {
    suspend fun create(username: String, passwordHash: String): User
    suspend fun findByUsername(username: String): User?
    suspend fun findById(id: Int): User?
    suspend fun existsByUsername(username: String): Boolean
}
