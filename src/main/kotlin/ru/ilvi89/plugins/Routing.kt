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


/**
 * Настройка маршрутизации HTTP запросов в Ktor приложении
 *
 * Маршрутизация (Routing) - это процесс определения того, какой код выполнить
 * в ответ на HTTP запрос с определенным URL и методом (GET, POST, PUT, DELETE)
 *
 * Ktor использует DSL (Domain Specific Language) для определения маршрутов,
 * что делает код более читаемым и выразительным
 *
 * Структура маршрутов:
 * - authRoutes() - маршруты для аутентификации (/auth/register, /auth/login, /auth/refresh)
 * - todoRoutes() - маршруты для работы с задачами (/lists/..)
 */
fun Application.configureRouting() {
    // routing {} - это DSL блок для определения маршрутов
    // Внутри этого блока мы определяем все HTTP endpoints нашего приложения
    // routing - это extension функция для Application, которая настраивает маршрутизацию
    routing {
        // authRoutes() - вызываем функцию, которая определяет маршруты аутентификации
        // Эта функция определена в файле AuthRoutes.kt
        // Добавляет маршруты: POST /auth/register, POST /auth/login, POST /auth/refresh
        authRoutes()
        
        // todoRoutes() - вызываем функцию, которая определяет маршруты для работы с задачами
        // Эта функция определена в файле TodoRoutes.kt
        // Добавляет маршруты: GET /lists, POST /lists, GET /lists/{id}, PUT /lists/{id}, DELETE /lists/{id}
        // и маршруты для элементов задач: POST /lists/{id}/items, PUT /lists/{id}/items/{itemId}, etc.
        todoRoutes()
    }
}
