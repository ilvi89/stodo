package ru.ilvi89.domain.usecase.todo

import ru.ilvi89.domain.repository.TodoListRepository

class GetUserListsUseCase(
    private val todoListRepository: TodoListRepository
) {
    suspend operator fun invoke(userId: Int): Result<List<ru.ilvi89.domain.model.TodoList>> {
        return try {
            val lists = todoListRepository.findByUserIdWithPermissions(userId)
            Result.success(lists)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
