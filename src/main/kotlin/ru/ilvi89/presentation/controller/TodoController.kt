package ru.ilvi89.presentation.controller

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import org.koin.core.component.KoinComponent
import ru.ilvi89.domain.model.AccessLevel
import ru.ilvi89.domain.repository.TodoItemRepository
import ru.ilvi89.domain.repository.TodoListRepository
import ru.ilvi89.domain.usecase.todo.CreateTodoListUseCase
import ru.ilvi89.domain.usecase.todo.GetUserListsUseCase
import ru.ilvi89.domain.usecase.todo.ManageTodoItemsUseCase
import ru.ilvi89.domain.usecase.todo.ShareTodoListUseCase
import ru.ilvi89.presentation.dto.todo.*

/**
 * Контроллер для обработки HTTP запросов работы с задачами
 * 
 * TodoController отвечает за:
 * - Обработку HTTP запросов для работы со списками задач
 * - Обработку HTTP запросов для работы с элементами задач
 * - Извлечение пользователя из JWT токена
 * - Проверку прав доступа к спискам и элементам
 * - Десериализацию входящих данных (DTO)
 * - Вызов соответствующих Use Cases
 * - Сериализацию ответов и отправку HTTP статусов
 * 
 * Архитектурная роль:
 * - Слой Presentation в Clean Architecture
 * - Адаптер между HTTP и бизнес-логикой
 * - Не содержит бизнес-логики, только координацию
 * - Интеграция с JWT аутентификацией
 * 
 * Безопасность:
 * - Все методы требуют JWT аутентификации
 * - Проверка прав доступа к спискам
 * - Валидация владения списками
 * - Защита от несанкционированного доступа
 */
class TodoController(
    /**
     * Репозиторий для работы со списками задач
     * Используется для проверки прав доступа и прямых операций
     */
    private val todoListRepository: TodoListRepository,
    
    /**
     * Репозиторий для работы с элементами задач
     * Используется для получения элементов списка
     */
    private val todoItemRepository: TodoItemRepository,
    
    /**
     * Use Case для создания списков задач
     * Внедряется через конструктор (Constructor Injection)
     */
    private val createTodoListUseCase: CreateTodoListUseCase,
    
    /**
     * Use Case для получения списков пользователя
     * Внедряется через конструктор (Constructor Injection)
     */
    private val getUserListsUseCase: GetUserListsUseCase,
    
    /**
     * Use Case для предоставления доступа к спискам
     * Внедряется через конструктор (Constructor Injection)
     */
    private val shareTodoListUseCase: ShareTodoListUseCase,
    
    /**
     * Use Case для управления элементами задач
     * Внедряется через конструктор (Constructor Injection)
     */
    private val manageTodoItemsUseCase: ManageTodoItemsUseCase,
) : KoinComponent {

    /**
     * Создание нового списка задач
     * 
     * @param call - объект HTTP вызова от Ktor
     * 
     * POST /lists - создание нового списка
     * Требует JWT аутентификации
     */
    suspend fun createList(call: ApplicationCall) {
        try {
            // === ДЕСЕРИАЛИЗАЦИЯ ЗАПРОСА ===
            
            // call.receive<CreateTodoListRequest>() - десериализация JSON тела запроса
            val request = call.receive<CreateTodoListRequest>()
            
            // === ИЗВЛЕЧЕНИЕ ПОЛЬЗОВАТЕЛЯ ===
            
            // getUserIdFromToken() - извлечение ID пользователя из JWT токена
            val userId = getUserIdFromToken(call)
            
            // === ВЫЗОВ USE CASE ===
            
            // createTodoListUseCase() - вызов бизнес-логики создания списка
            val result = createTodoListUseCase(request.title, userId)

            // === ОБРАБОТКА РЕЗУЛЬТАТА ===
            
            if (result.isSuccess) {
                // Успешное создание списка
                val todoList = result.getOrNull()!!
                
                // Отправка ответа с созданным списком
                // HttpStatusCode.Created - статус 201 (Created)
                call.respond(
                    HttpStatusCode.Created, TodoListResponse(
                        id = todoList.id,
                        title = todoList.title,
                        ownerId = todoList.ownerId,
                        createdAt = todoList.createdAt,
                        updatedAt = todoList.updatedAt
                    )
                )
            } else {
                // Ошибка создания списка
                call.respond(HttpStatusCode.BadRequest, result.exceptionOrNull()?.message ?: "Failed to create list")
            }
        } catch (e: Exception) {
            // Обработка ошибок десериализации
            call.respond(HttpStatusCode.BadRequest, "Invalid request format")
        }
    }

    /**
     * Получение всех списков пользователя
     * 
     * @param call - объект HTTP вызова от Ktor
     * 
     * GET /lists - получение всех доступных списков
     * Включает собственные списки и списки с предоставленными разрешениями
     */
    suspend fun getUserLists(call: ApplicationCall) {
        try {
            // === ИЗВЛЕЧЕНИЕ ПОЛЬЗОВАТЕЛЯ ===
            
            val userId = getUserIdFromToken(call)
            
            // === ВЫЗОВ USE CASE ===
            
            // getUserListsUseCase() - получение всех доступных списков
            val result = getUserListsUseCase(userId)

            // === ОБРАБОТКА РЕЗУЛЬТАТА ===
            
            if (result.isSuccess) {
                val lists = result.getOrNull()!!
                
                // Преобразование доменных моделей в DTO ответы
                val response = lists.map { list ->
                    TodoListResponse(
                        id = list.id,
                        title = list.title,
                        ownerId = list.ownerId,
                        createdAt = list.createdAt,
                        updatedAt = list.updatedAt
                    )
                }
                
                // Отправка списка списков
                call.respond(HttpStatusCode.OK, response)
            } else {
                call.respond(HttpStatusCode.InternalServerError, "Failed to get lists")
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.InternalServerError, "Error getting lists")
        }
    }

    /**
     * Получение списка с его элементами
     * 
     * @param call - объект HTTP вызова от Ktor
     * 
     * GET /lists/{id} - получение списка с элементами
     * Требует READ доступ к списку
     */
    suspend fun getListWithItems(call: ApplicationCall) {
        try {
            // === ИЗВЛЕЧЕНИЕ ПАРАМЕТРОВ ===
            
            // call.parameters["id"] - извлечение параметра из URL
            // ?.toInt() - безопасное преобразование в Int
            // ?: - elvis оператор для значения по умолчанию
            val listId = call.parameters["id"]?.toInt() ?: throw IllegalArgumentException("Invalid list ID")
            val userId = getUserIdFromToken(call)

            // === ПРОВЕРКА СУЩЕСТВОВАНИЯ СПИСКА ===
            
            val todoList = todoListRepository.findById(listId)
            if (todoList == null) {
                call.respond(HttpStatusCode.NotFound, "List not found")
                return
            }

            // === ПРОВЕРКА ПРАВ ДОСТУПА ===
            
            // hasPermission() - проверка READ доступа к списку
            if (!todoListRepository.hasPermission(userId, listId, AccessLevel.READ)) {
                call.respond(HttpStatusCode.Forbidden, "You don't have permission to view this list")
                return
            }

            // === ПОЛУЧЕНИЕ ЭЛЕМЕНТОВ СПИСКА ===
            
            val items = todoItemRepository.findByListId(listId)
            
            // === ПРЕОБРАЗОВАНИЕ В DTO ===
            
            val listResponse = TodoListResponse(
                id = todoList.id,
                title = todoList.title,
                ownerId = todoList.ownerId,
                createdAt = todoList.createdAt,
                updatedAt = todoList.updatedAt
            )
            
            val itemsResponse = items.map { item ->
                TodoItemResponse(
                    id = item.id,
                    listId = item.listId,
                    title = item.title,
                    description = item.description,
                    completed = item.completed,
                    createdAt = item.createdAt
                )
            }

            // === ОТПРАВКА ОТВЕТА ===
            
            // mapOf() - создание Map для структурированного ответа
            call.respond(
                HttpStatusCode.OK, mapOf(
                    "list" to listResponse,
                    "items" to itemsResponse
                )
            )
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest, "Invalid request")
        }
    }

    /**
     * Обновление названия списка
     * 
     * @param call - объект HTTP вызова от Ktor
     * 
     * PUT /lists/{id} - обновление списка
     * Требует WRITE доступ к списку
     */
    suspend fun updateList(call: ApplicationCall) {
        try {
            // === ИЗВЛЕЧЕНИЕ ПАРАМЕТРОВ ===
            
            val listId = call.parameters["id"]?.toInt() ?: throw IllegalArgumentException("Invalid list ID")
            val request = call.receive<CreateTodoListRequest>()
            val userId = getUserIdFromToken(call)

            // === ПРОВЕРКА ПРАВ ДОСТУПА ===
            
            // hasPermission() - проверка WRITE доступа к списку
            if (!todoListRepository.hasPermission(userId, listId, AccessLevel.WRITE)) {
                call.respond(HttpStatusCode.Forbidden, "You don't have permission to update this list")
                return
            }

            // === ОБНОВЛЕНИЕ СПИСКА ===
            
            val updatedList = todoListRepository.update(listId, request.title)
            if (updatedList != null) {
                // Успешное обновление
                call.respond(
                    HttpStatusCode.OK, TodoListResponse(
                        id = updatedList.id,
                        title = updatedList.title,
                        ownerId = updatedList.ownerId,
                        createdAt = updatedList.createdAt,
                        updatedAt = updatedList.updatedAt
                    )
                )
            } else {
                // Список не найден
                call.respond(HttpStatusCode.NotFound, "List not found")
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest, "Invalid request")
        }
    }

    /**
     * Удаление списка задач
     * 
     * @param call - объект HTTP вызова от Ktor
     * 
     * DELETE /lists/{id} - удаление списка
     * Только владелец может удалить список
     */
    suspend fun deleteList(call: ApplicationCall) {
        try {
            // === ИЗВЛЕЧЕНИЕ ПАРАМЕТРОВ ===
            
            val listId = call.parameters["id"]?.toInt() ?: throw IllegalArgumentException("Invalid list ID")
            val userId = getUserIdFromToken(call)

            // === ПРОВЕРКА СУЩЕСТВОВАНИЯ СПИСКА ===
            
            val todoList = todoListRepository.findById(listId)
            if (todoList == null) {
                call.respond(HttpStatusCode.NotFound, "List not found")
                return
            }

            // === ПРОВЕРКА ВЛАДЕНИЯ ===
            
            // Только владелец может удалить список
            if (todoList.ownerId != userId) {
                call.respond(HttpStatusCode.Forbidden, "Only the owner can delete this list")
                return
            }

            // === УДАЛЕНИЕ СПИСКА ===
            
            val success = todoListRepository.delete(listId)
            if (success) {
                call.respond(HttpStatusCode.OK, "List deleted successfully")
            } else {
                call.respond(HttpStatusCode.InternalServerError, "Failed to delete list")
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest, "Invalid request")
        }
    }

    /**
     * Предоставление доступа к списку другому пользователю
     * 
     * @param call - объект HTTP вызова от Ktor
     * 
     * POST /lists/{id}/share - предоставление доступа
     * Требует WRITE доступ к списку
     */
    suspend fun shareList(call: ApplicationCall) {
        try {
            // === ИЗВЛЕЧЕНИЕ ПАРАМЕТРОВ ===
            
            val listId = call.parameters["id"]?.toInt() ?: throw IllegalArgumentException("Invalid list ID")
            val request = call.receive<ShareListRequest>()
            val userId = getUserIdFromToken(call)

            // === ПРЕОБРАЗОВАНИЕ УРОВНЯ ДОСТУПА ===
            
            // when - выражение для преобразования строки в enum
            val accessLevel = when (request.accessLevel.uppercase()) {
                "READ" -> AccessLevel.READ
                "WRITE" -> AccessLevel.WRITE
                else -> throw IllegalArgumentException("Invalid access level")
            }

            // === ВЫЗОВ USE CASE ===
            
            val result = shareTodoListUseCase(listId, request.userId, accessLevel, userId)
            if (result.isSuccess) {
                call.respond(HttpStatusCode.OK, "List shared successfully")
            } else {
                call.respond(HttpStatusCode.BadRequest, result.exceptionOrNull()?.message ?: "Failed to share list")
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest, "Invalid request format")
        }
    }

    /**
     * Создание нового элемента задачи
     * 
     * @param call - объект HTTP вызова от Ktor
     * 
     * POST /lists/{id}/items - создание элемента в списке
     * Требует WRITE доступ к списку
     */
    suspend fun createItem(call: ApplicationCall) {
        try {
            // === ИЗВЛЕЧЕНИЕ ПАРАМЕТРОВ ===
            
            val listId = call.parameters["id"]?.toInt() ?: throw IllegalArgumentException("Invalid list ID")
            val request = call.receive<CreateTodoItemRequest>()
            val userId = getUserIdFromToken(call)

            // === ВЫЗОВ USE CASE ===
            
            // manageTodoItemsUseCase.createItem() - создание элемента с проверкой прав
            val result = manageTodoItemsUseCase.createItem(listId, request.title, request.description, userId)
            if (result.isSuccess) {
                val item = result.getOrNull()!!
                
                // Отправка ответа с созданным элементом
                call.respond(
                    HttpStatusCode.Created, TodoItemResponse(
                        id = item.id,
                        listId = item.listId,
                        title = item.title,
                        description = item.description,
                        completed = item.completed,
                        createdAt = item.createdAt
                    )
                )
            } else {
                call.respond(HttpStatusCode.BadRequest, result.exceptionOrNull()?.message ?: "Failed to create item")
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest, "Invalid request format")
        }
    }

    /**
     * Обновление элемента задачи
     * 
     * @param call - объект HTTP вызова от Ktor
     * 
     * PUT /lists/{id}/items/{itemId} - обновление элемента
     * Требует WRITE доступ к родительскому списку
     */
    suspend fun updateItem(call: ApplicationCall) {
        try {
            // === ИЗВЛЕЧЕНИЕ ПАРАМЕТРОВ ===
            
            val itemId = call.parameters["itemId"]?.toInt() ?: throw IllegalArgumentException("Invalid item ID")
            val request = call.receive<CreateTodoItemRequest>()
            val userId = getUserIdFromToken(call)

            // === ВЫЗОВ USE CASE ===
            
            // manageTodoItemsUseCase.updateItem() - обновление элемента с проверкой прав
            val result = manageTodoItemsUseCase.updateItem(itemId, request.title, request.description, false, userId)
            if (result.isSuccess) {
                val item = result.getOrNull()!!
                
                // Отправка ответа с обновленным элементом
                call.respond(
                    HttpStatusCode.OK, TodoItemResponse(
                        id = item.id,
                        listId = item.listId,
                        title = item.title,
                        description = item.description,
                        completed = item.completed,
                        createdAt = item.createdAt
                    )
                )
            } else {
                call.respond(HttpStatusCode.BadRequest, result.exceptionOrNull()?.message ?: "Failed to update item")
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest, "Invalid request format")
        }
    }

    /**
     * Удаление элемента задачи
     * 
     * @param call - объект HTTP вызова от Ktor
     * 
     * DELETE /lists/{id}/items/{itemId} - удаление элемента
     * Требует WRITE доступ к родительскому списку
     */
    suspend fun deleteItem(call: ApplicationCall) {
        try {
            // === ИЗВЛЕЧЕНИЕ ПАРАМЕТРОВ ===
            
            val itemId = call.parameters["itemId"]?.toInt() ?: throw IllegalArgumentException("Invalid item ID")
            val userId = getUserIdFromToken(call)

            // === ВЫЗОВ USE CASE ===
            
            // manageTodoItemsUseCase.deleteItem() - удаление элемента с проверкой прав
            val result = manageTodoItemsUseCase.deleteItem(itemId, userId)
            if (result.isSuccess) {
                call.respond(HttpStatusCode.OK, "Item deleted successfully")
            } else {
                call.respond(HttpStatusCode.BadRequest, result.exceptionOrNull()?.message ?: "Failed to delete item")
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest, "Invalid request")
        }
    }

    /**
     * Переключение статуса выполнения элемента
     * 
     * @param call - объект HTTP вызова от Ktor
     * 
     * PATCH /lists/{id}/items/{itemId}/toggle - переключение статуса
     * Требует WRITE доступ к родительскому списку
     */
    suspend fun toggleItem(call: ApplicationCall) {
        try {
            // === ИЗВЛЕЧЕНИЕ ПАРАМЕТРОВ ===
            
            val itemId = call.parameters["itemId"]?.toInt() ?: throw IllegalArgumentException("Invalid item ID")
            val userId = getUserIdFromToken(call)

            // === ВЫЗОВ USE CASE ===
            
            // manageTodoItemsUseCase.toggleItem() - переключение статуса с проверкой прав
            val result = manageTodoItemsUseCase.toggleItem(itemId, userId)
            if (result.isSuccess) {
                val item = result.getOrNull()!!
                
                // Отправка ответа с обновленным элементом
                call.respond(
                    HttpStatusCode.OK, TodoItemResponse(
                        id = item.id,
                        listId = item.listId,
                        title = item.title,
                        description = item.description,
                        completed = item.completed,
                        createdAt = item.createdAt
                    )
                )
            } else {
                call.respond(HttpStatusCode.BadRequest, result.exceptionOrNull()?.message ?: "Failed to toggle item")
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest, "Invalid request")
        }
    }

    /**
     * Извлечение ID пользователя из JWT токена
     * 
     * @param call - объект HTTP вызова от Ktor
     * @return Int - ID пользователя из токена
     * @throws IllegalArgumentException - если токен недействителен
     * 
     * private fun - приватная функция, доступна только внутри класса
     */
    private fun getUserIdFromToken(call: ApplicationCall): Int {
        // === ИЗВЛЕЧЕНИЕ PRINCIPAL ===
        
        // call.principal<JWTPrincipal>() - получение JWT principal из аутентификации
        val principal = call.principal<JWTPrincipal>()
        
        // === ИЗВЛЕЧЕНИЕ USER ID ===
        
        // principal?.payload?.getClaim("userId")?.asInt() - цепочка безопасных вызовов
        // principal? - проверка на null
        // .payload - получение payload токена
        // .getClaim("userId") - получение claim с userId
        // .asInt() - преобразование в Int
        // ?: - elvis оператор для значения по умолчанию
        return principal?.payload?.getClaim("userId")?.asInt() ?: throw IllegalArgumentException("Invalid token")
    }
}
