package ru.ilvi89.presentation.routes

import io.ktor.server.auth.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject
import ru.ilvi89.presentation.controller.TodoController
import kotlin.getValue

fun Route.todoRoutes() {
    val todoController: TodoController by inject()

    route("/lists") {
        authenticate("auth-jwt") {
            // Create a new list
            post {
                todoController.createList(call)
            }
            
            // Get all user's lists
            get {
                todoController.getUserLists(call)
            }
            
            // Get a specific list with items
            get("/{id}") {
                todoController.getListWithItems(call)
            }
            
            // Update list
            put("/{id}") {
                todoController.updateList(call)
            }
            
            // Delete list
            delete("/{id}") {
                todoController.deleteList(call)
            }
            
            // Share list
            post("/{id}/share") {
                todoController.shareList(call)
            }
            
            // Create todo item
            post("/{id}/items") {
                todoController.createItem(call)
            }
            
            // Update todo item
            put("/{id}/items/{itemId}") {
                todoController.updateItem(call)
            }
            
            // Delete todo item
            delete("/{id}/items/{itemId}") {
                todoController.deleteItem(call)
            }
            
            // Toggle todo item completion
            patch("/{id}/items/{itemId}/toggle") {
                todoController.toggleItem(call)
            }
        }
    }
}
