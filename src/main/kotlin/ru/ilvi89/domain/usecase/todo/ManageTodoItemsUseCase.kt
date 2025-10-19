package ru.ilvi89.domain.usecase.todo

import ru.ilvi89.domain.model.AccessLevel
import ru.ilvi89.domain.repository.TodoItemRepository
import ru.ilvi89.domain.repository.TodoListRepository

/**
 * Use Case для управления элементами задач
 * 
 * ManageTodoItemsUseCase отвечает за:
 * - Создание новых элементов задач
 * - Обновление существующих элементов
 * - Удаление элементов задач
 * - Переключение статуса выполнения
 * - Проверку прав доступа для всех операций
 * 
 * Особенности управления элементами:
 * - Все операции требуют WRITE доступ к родительскому списку
 * - Права доступа наследуются от родительского списка
 * - Проверка существования элемента перед операциями
 * - Валидация прав доступа для каждого действия
 * 
 * Безопасность:
 * - Проверка прав доступа перед каждой операцией
 * - Валидация существования элементов
 * - Защита от несанкционированного доступа
 * - Обработка ошибок доступа
 */
class ManageTodoItemsUseCase(
    /**
     * Репозиторий для работы с элементами задач
     * Используется для CRUD операций с элементами
     */
    private val todoItemRepository: TodoItemRepository,
    
    /**
     * Репозиторий для работы со списками задач
     * Используется для проверки прав доступа к спискам
     */
    private val todoListRepository: TodoListRepository
) {
    /**
     * Создание нового элемента задачи
     * 
     * @param listId - идентификатор родительского списка
     * @param title - название задачи
     * @param description - описание задачи (может быть null)
     * @param userId - идентификатор пользователя, выполняющего операцию
     * @return Result<TodoItem> - результат с созданным элементом или ошибкой
     * 
     * suspend fun - асинхронная функция для работы с базой данных
     * Result<TodoItem> - возвращает либо созданный элемент, либо ошибку
     */
    suspend fun createItem(listId: Int, title: String, description: String?, userId: Int): Result<ru.ilvi89.domain.model.TodoItem> {
        return try {
            // === ПРОВЕРКА ПРАВ ДОСТУПА ===
            
            // Проверка, имеет ли пользователь WRITE доступ к списку
            // hasPermission() - проверяет права доступа с учетом владения и разрешений
            // AccessLevel.WRITE - уровень доступа для создания/изменения элементов
            if (!todoListRepository.hasPermission(userId, listId, AccessLevel.WRITE)) {
                return Result.failure(IllegalArgumentException("You don't have permission to create items in this list"))
            }
            
            // === СОЗДАНИЕ ЭЛЕМЕНТА ===
            
            // Создание нового элемента в указанном списке
            // todoItemRepository.create() - сохраняет элемент и возвращает созданный объект
            val item = todoItemRepository.create(listId, title, description)
            
            // Возврат успешного результата с созданным элементом
            Result.success(item)
        } catch (e: Exception) {
            // Обработка любых неожиданных исключений
            Result.failure(e)
        }
    }
    
    /**
     * Обновление существующего элемента задачи
     * 
     * @param itemId - идентификатор элемента для обновления
     * @param title - новое название задачи
     * @param description - новое описание (может быть null)
     * @param completed - новый статус выполнения
     * @param userId - идентификатор пользователя, выполняющего операцию
     * @return Result<TodoItem> - результат с обновленным элементом или ошибкой
     */
    suspend fun updateItem(itemId: Int, title: String, description: String?, completed: Boolean, userId: Int): Result<ru.ilvi89.domain.model.TodoItem> {
        return try {
            // === ПОИСК ЭЛЕМЕНТА ===
            
            // Поиск элемента по ID
            // findById() возвращает TodoItem? (nullable)
            // ?: - elvis оператор, возвращает значение справа если слева null
            val item = todoItemRepository.findById(itemId) ?: return Result.failure(IllegalArgumentException("Item not found"))
            
            // === ПРОВЕРКА ПРАВ ДОСТУПА ===
            
            // Проверка прав доступа к родительскому списку элемента
            // item.listId - ID родительского списка из найденного элемента
            if (!todoListRepository.hasPermission(userId, item.listId, AccessLevel.WRITE)) {
                return Result.failure(IllegalArgumentException("You don't have permission to update this item"))
            }
            
            // === ОБНОВЛЕНИЕ ЭЛЕМЕНТА ===
            
            // Обновление элемента с новыми данными
            // update() возвращает TodoItem? (nullable)
            val updatedItem = todoItemRepository.update(itemId, title, description, completed)
            
            // Проверка успешности обновления
            if (updatedItem != null) {
                Result.success(updatedItem)
            } else {
                Result.failure(IllegalArgumentException("Failed to update item"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Удаление элемента задачи
     * 
     * @param itemId - идентификатор элемента для удаления
     * @param userId - идентификатор пользователя, выполняющего операцию
     * @return Result<Unit> - результат операции (успех или ошибка)
     * 
     * Unit - тип, означающий "нет возвращаемого значения"
     * Используется для операций, которые не возвращают данные
     */
    suspend fun deleteItem(itemId: Int, userId: Int): Result<Unit> {
        return try {
            // === ПОИСК ЭЛЕМЕНТА ===
            
            // Поиск элемента для получения информации о родительском списке
            val item = todoItemRepository.findById(itemId) ?: return Result.failure(IllegalArgumentException("Item not found"))
            
            // === ПРОВЕРКА ПРАВ ДОСТУПА ===
            
            // Проверка прав доступа к родительскому списку
            if (!todoListRepository.hasPermission(userId, item.listId, AccessLevel.WRITE)) {
                return Result.failure(IllegalArgumentException("You don't have permission to delete this item"))
            }
            
            // === УДАЛЕНИЕ ЭЛЕМЕНТА ===
            
            // Удаление элемента из базы данных
            // delete() возвращает Boolean - успех операции
            val success = todoItemRepository.delete(itemId)
            
            // Проверка успешности удаления
            if (success) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalArgumentException("Failed to delete item"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Переключение статуса выполнения элемента
     * 
     * @param itemId - идентификатор элемента
     * @param userId - идентификатор пользователя, выполняющего операцию
     * @return Result<TodoItem> - результат с обновленным элементом или ошибкой
     * 
     * Удобная функция для быстрого изменения статуса выполнения:
     * - Если completed = false, устанавливает true
     * - Если completed = true, устанавливает false
     */
    suspend fun toggleItem(itemId: Int, userId: Int): Result<ru.ilvi89.domain.model.TodoItem> {
        return try {
            // === ПОИСК ЭЛЕМЕНТА ===
            
            // Поиск элемента для получения информации о родительском списке
            val item = todoItemRepository.findById(itemId) ?: return Result.failure(IllegalArgumentException("Item not found"))
            
            // === ПРОВЕРКА ПРАВ ДОСТУПА ===
            
            // Проверка прав доступа к родительскому списку
            if (!todoListRepository.hasPermission(userId, item.listId, AccessLevel.WRITE)) {
                return Result.failure(IllegalArgumentException("You don't have permission to modify this item"))
            }
            
            // === ПЕРЕКЛЮЧЕНИЕ СТАТУСА ===
            
            // Переключение статуса выполнения элемента
            // toggleCompleted() возвращает TodoItem? (nullable)
            val updatedItem = todoItemRepository.toggleCompleted(itemId)
            
            // Проверка успешности переключения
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
