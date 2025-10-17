package ru.ilvi89.data.repository

import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import ru.ilvi89.data.database.tables.Permissions
import ru.ilvi89.data.database.tables.TodoLists
import ru.ilvi89.domain.model.AccessLevel
import ru.ilvi89.domain.model.Permission
import ru.ilvi89.domain.model.TodoList
import ru.ilvi89.domain.repository.TodoListRepository

class PostgresTodoListRepository : TodoListRepository {
    
    override suspend fun create(title: String, ownerId: Int): TodoList {
        return transaction {
            val now = System.currentTimeMillis()
            val id = TodoLists.insertAndGetId {
                it[TodoLists.title] = title
                it[TodoLists.ownerId] = ownerId
                it[TodoLists.createdAt] = now
                it[TodoLists.updatedAt] = now
            }.value
            
            TodoList(
                id = id,
                title = title,
                ownerId = ownerId,
                createdAt = now.toString(),
                updatedAt = now.toString()
            )
        }
    }
    
    override suspend fun findById(id: Int): TodoList? {
        return transaction {
            TodoLists.select(TodoLists.id eq id)
                .singleOrNull()
                ?.let { row ->
                    TodoList(
                        id = row[TodoLists.id].value,
                        title = row[TodoLists.title],
                        ownerId = row[TodoLists.ownerId],
                        createdAt = row[TodoLists.createdAt].toString(),
                        updatedAt = row[TodoLists.updatedAt].toString()
                    )
                }
        }
    }
    
    override suspend fun findByOwnerId(ownerId: Int): List<TodoList> {
        return transaction {
            TodoLists.select(TodoLists.ownerId eq ownerId)
                .map { row ->
                    TodoList(
                        id = row[TodoLists.id].value,
                        title = row[TodoLists.title],
                        ownerId = row[TodoLists.ownerId],
                        createdAt = row[TodoLists.createdAt].toString(),
                        updatedAt = row[TodoLists.updatedAt].toString()
                    )
                }
        }
    }
    
    override suspend fun findByUserIdWithPermissions(userId: Int): List<TodoList> {
        return transaction {
            // Get owned lists
            val ownedLists = TodoLists
                .selectAll()
                .where { TodoLists.ownerId eq userId }
                .map { row ->
                    TodoList(
                        id = row[TodoLists.id].value,
                        title = row[TodoLists.title],
                        ownerId = row[TodoLists.ownerId],
                        createdAt = row[TodoLists.createdAt].toString(),
                        updatedAt = row[TodoLists.updatedAt].toString()
                    )
                }
            
            // Get shared lists
            val sharedLists = (TodoLists innerJoin Permissions)
                .select(Permissions.userId eq userId)
                .map { row ->
                    TodoList(
                        id = row[TodoLists.id].value,
                        title = row[TodoLists.title],
                        ownerId = row[TodoLists.ownerId],
                        createdAt = row[TodoLists.createdAt].toString(),
                        updatedAt = row[TodoLists.updatedAt].toString()
                    )
                }
            
            (ownedLists + sharedLists).distinctBy { it.id }
        }
    }
    
    override suspend fun update(id: Int, title: String): TodoList? {
        return transaction {
            val updated = TodoLists.update({ TodoLists.id eq id }) {
                it[TodoLists.title] = title
                it[TodoLists.updatedAt] = System.currentTimeMillis()
            }
            
            if (updated > 0) {
                TodoLists.select(TodoLists.id eq id)
                    .single()
                    .let { row ->
                        TodoList(
                            id = row[TodoLists.id].value,
                            title = row[TodoLists.title],
                            ownerId = row[TodoLists.ownerId],
                            createdAt = row[TodoLists.createdAt].toString(),
                            updatedAt = row[TodoLists.updatedAt].toString()
                        )
                    }
            } else null
        }
    }
    
    override suspend fun delete(id: Int): Boolean {
        return transaction {
            // Delete permissions first (foreign key constraint)
            Permissions.deleteWhere { Permissions.listId eq id }
            // Delete todo items first (foreign key constraint)
            // Note: This should be handled by cascade delete or manually
            // For now, we'll assume todo items are deleted separately
            TodoLists.deleteWhere { TodoLists.id eq id } > 0
        }
    }
    
    override suspend fun shareList(listId: Int, userId: Int, accessLevel: AccessLevel): Permission {
        return transaction {
            val now = System.currentTimeMillis()
            val id = Permissions.insertAndGetId {
                it[Permissions.listId] = listId
                it[Permissions.userId] = userId
                it[Permissions.accessLevel] = accessLevel.name
                it[Permissions.sharedAt] = now
            }.value
            
            Permission(
                id = id,
                listId = listId,
                userId = userId,
                accessLevel = accessLevel,
                sharedAt = now.toString()
            )
        }
    }
    
    override suspend fun getPermissions(listId: Int): List<Permission> {
        return transaction {
            Permissions.select(Permissions.listId eq listId)
                .map { row ->
                    Permission(
                        id = row[Permissions.id].value,
                        listId = row[Permissions.listId],
                        userId = row[Permissions.userId],
                        accessLevel = AccessLevel.valueOf(row[Permissions.accessLevel]),
                        sharedAt = row[Permissions.sharedAt].toString()
                    )
                }
        }
    }
    
    override suspend fun hasPermission(userId: Int, listId: Int, requiredLevel: AccessLevel): Boolean {
        return transaction {
            // Check if user is owner
            val isOwner =             TodoLists.select((TodoLists.id eq listId) and (TodoLists.ownerId eq userId)).count() > 0
            
            if (isOwner) return@transaction true
            
            // Check shared permissions
            val userPermissions =             Permissions.select((Permissions.listId eq listId) and (Permissions.userId eq userId)).map { AccessLevel.valueOf(it[Permissions.accessLevel]) }
            
            when (requiredLevel) {
                AccessLevel.READ -> userPermissions.any { it == AccessLevel.READ || it == AccessLevel.WRITE }
                AccessLevel.WRITE -> userPermissions.any { it == AccessLevel.WRITE }
            }
        }
    }
}