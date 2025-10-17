package ru.ilvi89.data.repository

import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.less
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insertAndGetId
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import ru.ilvi89.data.database.tables.RefreshTokens
import ru.ilvi89.domain.model.RefreshToken
import ru.ilvi89.domain.repository.RefreshTokenRepository

class PostgresRefreshTokenRepository : RefreshTokenRepository {
    
    override suspend fun create(userId: Int, token: String, expiresAt: String): RefreshToken {
        return transaction {
            val now = System.currentTimeMillis()
            val expiresAtLong = expiresAt.toLongOrNull() ?: (now + 7 * 24 * 60 * 60 * 1000) // 7 days default
            
            val id = RefreshTokens.insertAndGetId {
                it[RefreshTokens.userId] = userId
                it[RefreshTokens.token] = token
                it[RefreshTokens.expiresAt] = expiresAtLong
                it[RefreshTokens.createdAt] = now
            }.value
            
            RefreshToken(
                id = id,
                userId = userId,
                token = token,
                expiresAt = expiresAt,
                createdAt = now.toString()
            )
        }
    }
    
    override suspend fun findByToken(token: String): RefreshToken? {
        return transaction {
            RefreshTokens.selectAll()
                .where { RefreshTokens.token eq token }
                .singleOrNull()
                ?.let { row ->
                    RefreshToken(
                        id = row[RefreshTokens.id].value,
                        userId = row[RefreshTokens.userId],
                        token = row[RefreshTokens.token],
                        expiresAt = row[RefreshTokens.expiresAt].toString(),
                        createdAt = row[RefreshTokens.createdAt].toString()
                    )
                }
        }
    }
    
    override suspend fun deleteByToken(token: String) {
        transaction {
            RefreshTokens.deleteWhere { RefreshTokens.token eq token }
        }
    }
    
    override suspend fun deleteByUserId(userId: Int) {
        transaction {
            RefreshTokens.deleteWhere { RefreshTokens.userId eq userId }
        }
    }
    
    override suspend fun deleteExpiredTokens() {
        transaction {
            val now = System.currentTimeMillis()
            RefreshTokens.deleteWhere { RefreshTokens.expiresAt less now }
        }
    }
}