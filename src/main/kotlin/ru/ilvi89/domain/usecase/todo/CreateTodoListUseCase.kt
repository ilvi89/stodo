package ru.ilvi89.domain.usecase.todo

import ru.ilvi89.domain.repository.TodoListRepository

class CreateTodoListUseCase(
    private val todoListRepository: TodoListRepository
) {
    suspend operator fun invoke(title: String, ownerId: Int): Result<ru.ilvi89.domain.model.TodoList> {
        return try {
            if (title.isBlank()) {
                return Result.failure(IllegalArgumentException("Title cannot be empty"))
            }
            
            val todoList = todoListRepository.create(title, ownerId)
            Result.success(todoList)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
