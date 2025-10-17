package ru.ilvi89.domain.usecase.todo

import ru.ilvi89.domain.model.AccessLevel
import ru.ilvi89.domain.repository.TodoItemRepository
import ru.ilvi89.domain.repository.TodoListRepository

class ManageTodoItemsUseCase(
    private val todoItemRepository: TodoItemRepository,
    private val todoListRepository: TodoListRepository
) {
    suspend fun createItem(listId: Int, title: String, description: String?, userId: Int): Result<ru.ilvi89.domain.model.TodoItem> {
        return try {
            if (!todoListRepository.hasPermission(userId, listId, AccessLevel.WRITE)) {
                return Result.failure(IllegalArgumentException("You don't have permission to create items in this list"))
            }
            
            val item = todoItemRepository.create(listId, title, description)
            Result.success(item)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateItem(itemId: Int, title: String, description: String?, completed: Boolean, userId: Int): Result<ru.ilvi89.domain.model.TodoItem> {
        return try {
            val item = todoItemRepository.findById(itemId) ?: return Result.failure(IllegalArgumentException("Item not found"))
            
            if (!todoListRepository.hasPermission(userId, item.listId, AccessLevel.WRITE)) {
                return Result.failure(IllegalArgumentException("You don't have permission to update this item"))
            }
            
            val updatedItem = todoItemRepository.update(itemId, title, description, completed)
            if (updatedItem != null) {
                Result.success(updatedItem)
            } else {
                Result.failure(IllegalArgumentException("Failed to update item"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun deleteItem(itemId: Int, userId: Int): Result<Unit> {
        return try {
            val item = todoItemRepository.findById(itemId) ?: return Result.failure(IllegalArgumentException("Item not found"))
            
            if (!todoListRepository.hasPermission(userId, item.listId, AccessLevel.WRITE)) {
                return Result.failure(IllegalArgumentException("You don't have permission to delete this item"))
            }
            
            val success = todoItemRepository.delete(itemId)
            if (success) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalArgumentException("Failed to delete item"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun toggleItem(itemId: Int, userId: Int): Result<ru.ilvi89.domain.model.TodoItem> {
        return try {
            val item = todoItemRepository.findById(itemId) ?: return Result.failure(IllegalArgumentException("Item not found"))
            
            if (!todoListRepository.hasPermission(userId, item.listId, AccessLevel.WRITE)) {
                return Result.failure(IllegalArgumentException("You don't have permission to modify this item"))
            }
            
            val updatedItem = todoItemRepository.toggleCompleted(itemId)
            if (updatedItem != null) {
                Result.success(updatedItem)
            } else {
                Result.failure(IllegalArgumentException("Failed to toggle item"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
