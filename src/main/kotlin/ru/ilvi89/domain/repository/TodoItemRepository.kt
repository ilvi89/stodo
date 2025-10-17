package ru.ilvi89.domain.repository

import ru.ilvi89.domain.model.TodoItem

interface TodoItemRepository {
    suspend fun create(listId: Int, title: String, description: String?): TodoItem
    suspend fun findByListId(listId: Int): List<TodoItem>
    suspend fun findById(id: Int): TodoItem?
    suspend fun update(id: Int, title: String, description: String?, completed: Boolean): TodoItem?
    suspend fun delete(id: Int): Boolean
    suspend fun toggleCompleted(id: Int): TodoItem?
}
