package ru.ilvi89.domain.usecase.todo

import ru.ilvi89.domain.model.AccessLevel
import ru.ilvi89.domain.repository.TodoListRepository

class ShareTodoListUseCase(
    private val todoListRepository: TodoListRepository
) {
    suspend operator fun invoke(listId: Int, userId: Int, accessLevel: AccessLevel, requesterId: Int): Result<ru.ilvi89.domain.model.Permission> {
        return try {
            // Check if requester has WRITE permission or is owner
            if (!todoListRepository.hasPermission(requesterId, listId, AccessLevel.WRITE)) {
                return Result.failure(IllegalArgumentException("You don't have permission to share this list"))
            }
            
            val permission = todoListRepository.shareList(listId, userId, accessLevel)
            Result.success(permission)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
