package ru.ilvi89.domain.usecase.todo

import ru.ilvi89.domain.model.AccessLevel
import ru.ilvi89.domain.repository.TodoListRepository

/**
 * Use Case для предоставления доступа к списку задач другому пользователю
 * 
 * ShareTodoListUseCase отвечает за:
 * - Проверку прав доступа запрашивающего пользователя
 * - Предоставление доступа к списку другому пользователю
 * - Создание разрешения с указанным уровнем доступа
 * - Возврат созданного разрешения
 * 
 * Особенности совместного использования:
 * - Только владелец или пользователь с WRITE доступом может делиться списком
 * - Можно предоставить READ или WRITE доступ
 * - Разрешение создается для конкретного пользователя
 * - Время предоставления доступа фиксируется автоматически
 * 
 * Бизнес-правила:
 * - Запрашивающий должен иметь WRITE доступ к списку
 * - Получатель должен существовать в системе
 * - Уровень доступа должен быть READ или WRITE
 * - Разрешение создается или обновляется при повторном запросе
 */
class ShareTodoListUseCase(
    /**
     * Репозиторий для работы со списками задач
     * Используется для проверки прав доступа и создания разрешений
     */
    private val todoListRepository: TodoListRepository
) {
    /**
     * Предоставление доступа к списку задач другому пользователю
     * 
     * @param listId - идентификатор списка для предоставления доступа
     * @param userId - идентификатор пользователя, которому предоставляется доступ
     * @param accessLevel - уровень доступа (READ или WRITE)
     * @param requesterId - идентификатор пользователя, запрашивающего предоставление доступа
     * @return Result<Permission> - результат с созданным разрешением или ошибкой
     * 
     * suspend operator fun invoke() - асинхронная функция-оператор
     * Result<Permission> - возвращает либо созданное разрешение, либо ошибку
     * 
     * ru.ilvi89.domain.model.Permission - полное имя класса для избежания конфликтов
     */
    suspend operator fun invoke(listId: Int, userId: Int, accessLevel: AccessLevel, requesterId: Int): Result<ru.ilvi89.domain.model.Permission> {
        // try-catch блок для обработки исключений
        return try {
            // === ПРОВЕРКА ПРАВ ДОСТУПА ===
            
            // Проверка, имеет ли запрашивающий пользователь WRITE доступ к списку
            // hasPermission() - проверяет права доступа с учетом владения и разрешений
            // AccessLevel.WRITE - уровень доступа, необходимый для предоставления доступа другим
            // 
            // Только владелец списка или пользователь с WRITE доступом может делиться списком
            if (!todoListRepository.hasPermission(requesterId, listId, AccessLevel.WRITE)) {
                return Result.failure(IllegalArgumentException("You don't have permission to share this list"))
            }
            
            // === СОЗДАНИЕ РАЗРЕШЕНИЯ ===
            
            // Предоставление доступа к списку указанному пользователю
            // shareList() - создает или обновляет разрешение для пользователя
            // Возвращает созданное/обновленное разрешение с присвоенным ID
            val permission = todoListRepository.shareList(listId, userId, accessLevel)
            
            // Возврат успешного результата с созданным разрешением
            Result.success(permission)
        } catch (e: Exception) {
            // Обработка любых неожиданных исключений
            // Например: ошибки базы данных, нарушения ограничений
            Result.failure(e)
        }
    }
}
