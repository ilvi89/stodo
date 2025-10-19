package ru.ilvi89.presentation.controller

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import org.koin.core.component.KoinComponent
import ru.ilvi89.domain.usecase.auth.LoginUseCase
import ru.ilvi89.domain.usecase.auth.RefreshTokenUseCase
import ru.ilvi89.domain.usecase.auth.RegisterUseCase
import ru.ilvi89.presentation.dto.auth.*

/**
 * Контроллер для обработки HTTP запросов аутентификации
 * 
 * AuthController отвечает за:
 * - Обработку HTTP запросов аутентификации
 * - Десериализацию входящих данных (DTO)
 * - Вызов соответствующих Use Cases
 * - Сериализацию ответов и отправку HTTP статусов
 * - Обработку ошибок и исключений
 * 
 * Архитектурная роль:
 * - Слой Presentation в Clean Architecture
 * - Адаптер между HTTP и бизнес-логикой
 * - Не содержит бизнес-логики, только координацию
 * 
 * KoinComponent - интерфейс для интеграции с Koin DI
 * Позволяет использовать by inject() для получения зависимостей
 */
class AuthController(
    /**
     * Use Case для регистрации пользователей
     * Внедряется через конструктор (Constructor Injection)
     */
    private val registerUseCase: RegisterUseCase,
    
    /**
     * Use Case для аутентификации пользователей
     * Внедряется через конструктор (Constructor Injection)
     */
    private val loginUseCase: LoginUseCase,
    
    /**
     * Use Case для обновления access токенов
     * Внедряется через конструктор (Constructor Injection)
     */
    private val refreshTokenUseCase: RefreshTokenUseCase,
) : KoinComponent {

    /**
     * Обработка HTTP запроса регистрации пользователя
     * 
     * @param call - объект HTTP вызова от Ktor
     * 
     * suspend fun - асинхронная функция для работы с корутинами
     * ApplicationCall - объект, представляющий HTTP запрос/ответ
     * 
     * Процесс обработки:
     * 1. Десериализация JSON в RegisterRequest
     * 2. Вызов RegisterUseCase
     * 3. Обработка результата и отправка HTTP ответа
     */
    suspend fun register(call: ApplicationCall) {
        // try-catch блок для обработки исключений десериализации
        try {
            // === ДЕСЕРИАЛИЗАЦИЯ ЗАПРОСА ===
            
            // call.receive<RegisterRequest>() - десериализация JSON тела запроса
            // Автоматически преобразует JSON в объект RegisterRequest
            val request = call.receive<RegisterRequest>()
            
            // === ВЫЗОВ USE CASE ===
            
            // Вызов бизнес-логики регистрации
            // registerUseCase() - оператор invoke, вызывается как функция
            val result = registerUseCase(request.username, request.password)

            // === ОБРАБОТКА РЕЗУЛЬТАТА ===
            
            // Проверка успешности операции
            // result.isSuccess - свойство Result для проверки успеха
            if (result.isSuccess) {
                // Успешная регистрация
                // call.respond() - отправка HTTP ответа
                // HttpStatusCode.Created - статус 201 (Created)
                call.respond(HttpStatusCode.Created, "User registered successfully")
            } else {
                // Ошибка регистрации
                // HttpStatusCode.BadRequest - статус 400 (Bad Request)
                // result.exceptionOrNull() - получение исключения из Result
                // ?: - elvis оператор для значения по умолчанию
                call.respond(HttpStatusCode.BadRequest, result.exceptionOrNull()?.message ?: "Registration failed")
            }
        } catch (e: Exception) {
            // Обработка ошибок десериализации или других исключений
            // Например: неверный JSON формат, отсутствующие поля
            call.respond(HttpStatusCode.BadRequest, "Invalid request format")
        }
    }

    /**
     * Обработка HTTP запроса аутентификации пользователя
     * 
     * @param call - объект HTTP вызова от Ktor
     * 
     * Возвращает пару токенов (access + refresh) при успешной аутентификации
     */
    suspend fun login(call: ApplicationCall) {
        try {
            // === ДЕСЕРИАЛИЗАЦИЯ ЗАПРОСА ===
            
            // Десериализация JSON в LoginRequest
            val request = call.receive<LoginRequest>()
            
            // === ВЫЗОВ USE CASE ===
            
            // Вызов бизнес-логики аутентификации
            val result = loginUseCase(request.username, request.password)

            // === ОБРАБОТКА РЕЗУЛЬТАТА ===
            
            if (result.isSuccess) {
                // Успешная аутентификация
                // result.getOrNull()!! - получение значения из Result
                // !! - оператор not-null assertion (гарантируем, что значение не null)
                val tokenPair = result.getOrNull()!!
                
                // Отправка ответа с токенами
                // HttpStatusCode.OK - статус 200 (OK)
                // TokenResponse - DTO для ответа с токенами
                call.respond(
                    HttpStatusCode.OK, TokenResponse(
                        accessToken = tokenPair.accessToken,
                        refreshToken = tokenPair.refreshToken
                    )
                )
            } else {
                // Ошибка аутентификации
                // HttpStatusCode.Unauthorized - статус 401 (Unauthorized)
                call.respond(HttpStatusCode.Unauthorized, result.exceptionOrNull()?.message ?: "Login failed")
            }
        } catch (e: Exception) {
            // Обработка ошибок десериализации
            call.respond(HttpStatusCode.BadRequest, "Invalid request format")
        }
    }

    /**
     * Обработка HTTP запроса обновления access токена
     * 
     * @param call - объект HTTP вызова от Ktor
     * 
     * Использует refresh токен для получения нового access токена
     */
    suspend fun refresh(call: ApplicationCall) {
        try {
            // === ДЕСЕРИАЛИЗАЦИЯ ЗАПРОСА ===
            
            // Десериализация JSON в RefreshRequest
            val request = call.receive<RefreshRequest>()
            
            // === ВЫЗОВ USE CASE ===
            
            // Вызов бизнес-логики обновления токена
            val result = refreshTokenUseCase(request.refreshToken)

            // === ОБРАБОТКА РЕЗУЛЬТАТА ===
            
            if (result.isSuccess) {
                // Успешное обновление токена
                val accessToken = result.getOrNull()!!
                
                // Отправка ответа с новым access токеном
                // RefreshResponse - DTO для ответа с обновленным токеном
                call.respond(HttpStatusCode.OK, RefreshResponse(accessToken = accessToken))
            } else {
                // Ошибка обновления токена
                // HttpStatusCode.Unauthorized - статус 401 (Unauthorized)
                call.respond(HttpStatusCode.Unauthorized, result.exceptionOrNull()?.message ?: "Token refresh failed")
            }
        } catch (e: Exception) {
            // Обработка ошибок десериализации
            call.respond(HttpStatusCode.BadRequest, "Invalid request format")
        }
    }
}
