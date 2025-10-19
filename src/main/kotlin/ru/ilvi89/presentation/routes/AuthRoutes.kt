package ru.ilvi89.presentation.routes

import io.ktor.http.ContentType
import io.ktor.server.response.respondText
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject
import ru.ilvi89.presentation.controller.AuthController

/**
 * Функция для настройки маршрутов аутентификации
 * 
 * authRoutes() отвечает за:
 * - Определение HTTP эндпоинтов для аутентификации
 * - Связывание URL путей с методами контроллера
 * - Настройку HTTP методов (GET, POST)
 * - Группировку связанных маршрутов
 * 
 * Ktor Routing:
 * - DSL для определения маршрутов
 * - Поддержка различных HTTP методов
 * - Вложенные маршруты и группировка
 * - Интеграция с DI контейнером
 * 
 * @param Route - расширение функции для Route builder
 * Позволяет определять маршруты внутри существующего Route
 */
fun Route.authRoutes() {
    // === ВНЕДРЕНИЕ ЗАВИСИМОСТЕЙ ===
    
    // by inject() - делегат Koin для внедрения зависимостей
    // AuthController - контроллер для обработки HTTP запросов аутентификации
    // val authController - ленивая инициализация при первом обращении
    val authController: AuthController by inject()

    // === КОРНЕВОЙ МАРШРУТ ===
    
    // get("/") - определение GET маршрута для корневого пути
    // Используется для проверки работоспособности сервера
    get("/") {
        // call.respondText() - отправка текстового ответа
        // ContentType.Text.Html - указание типа контента как HTML
        // "<h1>Hello World!</h1>" - простой HTML для проверки
        call.respondText("<h1>Hello World!</h1>", ContentType.Text.Html)
    }

    // === ГРУППИРОВКА МАРШРУТОВ АУТЕНТИФИКАЦИИ ===
    
    // route("/auth") - создание группы маршрутов с префиксом "/auth"
    // Все маршруты внутри будут иметь префикс "/auth"
    route("/auth") {
        
        // === РЕГИСТРАЦИЯ ПОЛЬЗОВАТЕЛЯ ===
        
        // post("/register") - определение POST маршрута для регистрации
        // Полный путь: POST /auth/register
        // POST метод используется для создания новых ресурсов
        post("/register") {
            // Вызов метода контроллера для обработки регистрации
            // authController.register(call) - передача HTTP вызова в контроллер
            authController.register(call)
        }

        // === АУТЕНТИФИКАЦИЯ ПОЛЬЗОВАТЕЛЯ ===
        
        // post("/login") - определение POST маршрута для входа
        // Полный путь: POST /auth/login
        // POST метод используется для отправки учетных данных
        post("/login") {
            // Вызов метода контроллера для обработки аутентификации
            // authController.login(call) - передача HTTP вызова в контроллер
            authController.login(call)
        }

        // === ОБНОВЛЕНИЕ ТОКЕНА ===
        
        // post("/refresh") - определение POST маршрута для обновления токена
        // Полный путь: POST /auth/refresh
        // POST метод используется для отправки refresh токена
        post("/refresh") {
            // Вызов метода контроллера для обработки обновления токена
            // authController.refresh(call) - передача HTTP вызова в контроллер
            authController.refresh(call)
        }
    }
}