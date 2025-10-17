package ru.ilvi89.domain.repository

import ru.ilvi89.domain.model.TodoList
import ru.ilvi89.domain.model.Permission

interface TodoListRepository {
    suspend fun create(title: String, ownerId: Int): TodoList
    suspend fun findById(id: Int): TodoList?
    suspend fun findByOwnerId(ownerId: Int): List<TodoList>
    suspend fun findByUserIdWithPermissions(userId: Int): List<TodoList>
    suspend fun update(id: Int, title: String): TodoList?
    suspend fun delete(id: Int): Boolean
    suspend fun shareList(listId: Int, userId: Int, accessLevel: ru.ilvi89.domain.model.AccessLevel): Permission
    suspend fun getPermissions(listId: Int): List<Permission>
    suspend fun hasPermission(userId: Int, listId: Int, requiredLevel: ru.ilvi89.domain.model.AccessLevel): Boolean
}
