package ru.ilvi89.data.database.tables

import org.jetbrains.exposed.dao.id.IntIdTable

object Users : IntIdTable("users") {
    val username = varchar("username", 50).uniqueIndex()
    val passwordHash = varchar("password_hash", 255)
    val createdAt = long("created_at")
}

object TodoLists : IntIdTable("todo_lists") {
    val title = varchar("title", 255)
    val ownerId = integer("owner_id").references(Users.id)
    val createdAt = long("created_at")
    val updatedAt = long("updated_at")
}

object TodoItems : IntIdTable("todo_items") {
    val listId = integer("list_id").references(TodoLists.id)
    val title = varchar("title", 255)
    val description = text("description").nullable()
    val completed = bool("completed").default(false)
    val createdAt = long("created_at")
}

object RefreshTokens : IntIdTable("refresh_tokens") {
    val userId = integer("user_id").references(Users.id)
    val token = varchar("token", 255).uniqueIndex()
    val expiresAt = long("expires_at")
    val createdAt = long("created_at")
}

object Permissions : IntIdTable("permissions") {
    val listId = integer("list_id").references(TodoLists.id)
    val userId = integer("user_id").references(Users.id)
    val accessLevel = varchar("access_level", 10) // READ or WRITE
    val sharedAt = long("shared_at")
}