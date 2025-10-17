package ru.ilvi89.plugins

import io.ktor.http.ContentType
import io.ktor.server.application.*
import io.ktor.server.response.respondText
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject
import ru.ilvi89.presentation.controller.AuthController
import ru.ilvi89.presentation.controller.TodoController
import ru.ilvi89.presentation.routes.authRoutes
import ru.ilvi89.presentation.routes.todoRoutes

fun Application.configureRouting() {
    routing {
        authRoutes()
        todoRoutes()
    }
}
