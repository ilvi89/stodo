package ru.ilvi89.domain.repository

import ru.ilvi89.domain.model.RefreshToken

interface RefreshTokenRepository {
    suspend fun create(userId: Int, token: String, expiresAt: String): RefreshToken
    suspend fun findByToken(token: String): RefreshToken?
    suspend fun deleteByToken(token: String)
    suspend fun deleteByUserId(userId: Int)
    suspend fun deleteExpiredTokens()
}
