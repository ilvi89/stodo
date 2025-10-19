package ru.ilvi89.domain.usecase.todo

import ru.ilvi89.domain.repository.TodoListRepository

/**
 * Use Case для создания нового списка задач
 * 
 * CreateTodoListUseCase отвечает за:
 * - Валидацию названия списка
 * - Создание нового списка задач
 * - Назначение владельца списка
 * - Возврат созданного списка
 * 
 * Особенности создания списка:
 * - Список создается как приватный (доступен только владельцу)
 * - Владелец автоматически получает полные права (READ/WRITE/DELETE)
 * - Название списка не должно быть пустым
 * - Время создания и обновления устанавливается автоматически
 * 
 * Бизнес-правила:
 * - Название списка обязательно
 * - Название не может быть пустой строкой или содержать только пробелы
 * - Владелец должен существовать в системе
 */
class CreateTodoListUseCase(
    /**
     * Репозиторий для работы со списками задач
     * Используется для создания нового списка в базе данных
     */
    private val todoListRepository: TodoListRepository
) {
    /**
     * Создание нового списка задач
     * 
     * @param title - название списка задач
     * @param ownerId - идентификатор владельца списка
     * @return Result<TodoList> - результат с созданным списком или ошибкой
     * 
     * suspend operator fun invoke() - асинхронная функция-оператор
     * Result<TodoList> - возвращает либо созданный список, либо ошибку
     * 
     * ru.ilvi89.domain.model.TodoList - полное имя класса для избежания конфликтов
     */
    suspend operator fun invoke(title: String, ownerId: Int): Result<ru.ilvi89.domain.model.TodoList> {
        // try-catch блок для обработки исключений
        return try {
            // === ВАЛИДАЦИЯ ВХОДНЫХ ДАННЫХ ===
            
            // Проверка, что название списка не пустое
            // isBlank() - проверяет, что строка пустая или содержит только пробелы
            if (title.isBlank()) {
                // return - досрочный выход из функции
                // IllegalArgumentException - исключение для неверных аргументов
                return Result.failure(IllegalArgumentException("Title cannot be empty"))
            }
            
            // === СОЗДАНИЕ СПИСКА ===
            
            // Создание нового списка в базе данных
            // todoListRepository.create() - сохраняет список и возвращает созданный объект
            // Автоматически устанавливает:
            // - Уникальный ID
            // - Время создания (createdAt)
            // - Время обновления (updatedAt)
            // - Владельца списка (ownerId)
            val todoList = todoListRepository.create(title, ownerId)
            
            // Возврат успешного результата с созданным списком
            Result.success(todoList)
        } catch (e: Exception) {
            // Обработка любых неожиданных исключений
            // Например: ошибки базы данных, нарушения ограничений
            Result.failure(e)
        }
    }
}
