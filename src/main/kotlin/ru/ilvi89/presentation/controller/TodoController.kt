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

class TodoController(
    private val todoListRepository: TodoListRepository,
    private val todoItemRepository: TodoItemRepository,
    private val createTodoListUseCase: CreateTodoListUseCase,
    private val getUserListsUseCase: GetUserListsUseCase,
    private val shareTodoListUseCase: ShareTodoListUseCase,
    private val manageTodoItemsUseCase: ManageTodoItemsUseCase,
) : KoinComponent {

    suspend fun createList(call: ApplicationCall) {
        try {
            val request = call.receive<CreateTodoListRequest>()
            val userId = getUserIdFromToken(call)
            val result = createTodoListUseCase(request.title, userId)

            if (result.isSuccess) {
                val todoList = result.getOrNull()!!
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
                call.respond(HttpStatusCode.BadRequest, result.exceptionOrNull()?.message ?: "Failed to create list")
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest, "Invalid request format")
        }
    }

    suspend fun getUserLists(call: ApplicationCall) {
        try {
            val userId = getUserIdFromToken(call)
            val result = getUserListsUseCase(userId)

            if (result.isSuccess) {
                val lists = result.getOrNull()!!
                val response = lists.map { list ->
                    TodoListResponse(
                        id = list.id,
                        title = list.title,
                        ownerId = list.ownerId,
                        createdAt = list.createdAt,
                        updatedAt = list.updatedAt
                    )
                }
                call.respond(HttpStatusCode.OK, response)
            } else {
                call.respond(HttpStatusCode.InternalServerError, "Failed to get lists")
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.InternalServerError, "Error getting lists")
        }
    }

    suspend fun getListWithItems(call: ApplicationCall) {
        try {
            val listId = call.parameters["id"]?.toInt() ?: throw IllegalArgumentException("Invalid list ID")
            val userId = getUserIdFromToken(call)

            val todoList = todoListRepository.findById(listId)
            if (todoList == null) {
                call.respond(HttpStatusCode.NotFound, "List not found")
                return
            }

            if (!todoListRepository.hasPermission(userId, listId, AccessLevel.READ)) {
                call.respond(HttpStatusCode.Forbidden, "You don't have permission to view this list")
                return
            }

            val items = todoItemRepository.findByListId(listId)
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

    suspend fun updateList(call: ApplicationCall) {
        try {
            val listId = call.parameters["id"]?.toInt() ?: throw IllegalArgumentException("Invalid list ID")
            val request = call.receive<CreateTodoListRequest>()
            val userId = getUserIdFromToken(call)

            if (!todoListRepository.hasPermission(userId, listId, AccessLevel.WRITE)) {
                call.respond(HttpStatusCode.Forbidden, "You don't have permission to update this list")
                return
            }

            val updatedList = todoListRepository.update(listId, request.title)
            if (updatedList != null) {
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
                call.respond(HttpStatusCode.NotFound, "List not found")
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest, "Invalid request")
        }
    }

    suspend fun deleteList(call: ApplicationCall) {
        try {
            val listId = call.parameters["id"]?.toInt() ?: throw IllegalArgumentException("Invalid list ID")
            val userId = getUserIdFromToken(call)

            val todoList = todoListRepository.findById(listId)
            if (todoList == null) {
                call.respond(HttpStatusCode.NotFound, "List not found")
                return
            }

            // Only owner can delete
            if (todoList.ownerId != userId) {
                call.respond(HttpStatusCode.Forbidden, "Only the owner can delete this list")
                return
            }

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

    suspend fun shareList(call: ApplicationCall) {
        try {
            val listId = call.parameters["id"]?.toInt() ?: throw IllegalArgumentException("Invalid list ID")
            val request = call.receive<ShareListRequest>()
            val userId = getUserIdFromToken(call)

            val accessLevel = when (request.accessLevel.uppercase()) {
                "READ" -> AccessLevel.READ
                "WRITE" -> AccessLevel.WRITE
                else -> throw IllegalArgumentException("Invalid access level")
            }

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

    suspend fun createItem(call: ApplicationCall) {
        try {
            val listId = call.parameters["id"]?.toInt() ?: throw IllegalArgumentException("Invalid list ID")
            val request = call.receive<CreateTodoItemRequest>()
            val userId = getUserIdFromToken(call)

            val result = manageTodoItemsUseCase.createItem(listId, request.title, request.description, userId)
            if (result.isSuccess) {
                val item = result.getOrNull()!!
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

    suspend fun updateItem(call: ApplicationCall) {
        try {
            val itemId = call.parameters["itemId"]?.toInt() ?: throw IllegalArgumentException("Invalid item ID")
            val request = call.receive<CreateTodoItemRequest>()
            val userId = getUserIdFromToken(call)

            val result = manageTodoItemsUseCase.updateItem(itemId, request.title, request.description, false, userId)
            if (result.isSuccess) {
                val item = result.getOrNull()!!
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

    suspend fun deleteItem(call: ApplicationCall) {
        try {
            val itemId = call.parameters["itemId"]?.toInt() ?: throw IllegalArgumentException("Invalid item ID")
            val userId = getUserIdFromToken(call)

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

    suspend fun toggleItem(call: ApplicationCall) {
        try {
            val itemId = call.parameters["itemId"]?.toInt() ?: throw IllegalArgumentException("Invalid item ID")
            val userId = getUserIdFromToken(call)

            val result = manageTodoItemsUseCase.toggleItem(itemId, userId)
            if (result.isSuccess) {
                val item = result.getOrNull()!!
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

    private fun getUserIdFromToken(call: ApplicationCall): Int {
        val principal = call.principal<JWTPrincipal>()
        return principal?.payload?.getClaim("userId")?.asInt() ?: throw IllegalArgumentException("Invalid token")
    }
}
