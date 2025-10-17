package ru.ilvi89.data.repository

import org.jetbrains.exposed.sql.insertAndGetId
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import ru.ilvi89.data.database.tables.Users
import ru.ilvi89.domain.model.User
import ru.ilvi89.domain.repository.UserRepository

class PostgresUserRepository : UserRepository {

    override suspend fun create(username: String, passwordHash: String): User {
        return transaction {
            val now = System.currentTimeMillis()
            val id = Users.insertAndGetId {
                it[Users.username] = username
                it[Users.passwordHash] = passwordHash
                it[Users.createdAt] = now
            }.value

            User(
                id = id,
                username = username,
                passwordHash = passwordHash,
                createdAt = now.toString()
            )
        }
    }

    override suspend fun findByUsername(username: String): User? {
        return transaction {
            Users.selectAll()
                .where { Users.username eq username }
                .singleOrNull()
                ?.let { row ->
                    User(
                        id = row[Users.id].value,
                        username = row[Users.username],
                        passwordHash = row[Users.passwordHash],
                        createdAt = row[Users.createdAt].toString()
                    )
                }
        }
    }

    override suspend fun findById(id: Int): User? {
        return transaction {
            Users.selectAll()
                .where { Users.id eq id }
                .singleOrNull()
                ?.let { row ->
                    User(
                        id = row[Users.id].value,
                        username = row[Users.username],
                        passwordHash = row[Users.passwordHash],
                        createdAt = row[Users.createdAt].toString()
                    )
                }
        }
    }

    override suspend fun existsByUsername(username: String): Boolean {
        return transaction {
            Users.selectAll()
                .where { Users.username eq username }
                .count() > 0
        }
    }
}