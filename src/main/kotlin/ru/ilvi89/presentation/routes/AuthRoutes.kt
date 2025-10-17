package ru.ilvi89.presentation.routes

import io.ktor.http.ContentType
import io.ktor.server.response.respondText
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject
import ru.ilvi89.presentation.controller.AuthController

fun Route.authRoutes() {
    val authController: AuthController by inject()

    get("/") {
        call.respondText("<h1>Hello World!</h1>", ContentType.Text.Html)
    }

    route("/auth") {
        post("/register") {
            authController.register(call)
        }

        post("/login") {
            authController.login(call)
        }

        post("/refresh") {
            authController.refresh(call)
        }
    }
}