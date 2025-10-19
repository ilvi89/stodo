package ru.ilvi89.presentation.dto.auth

import kotlinx.serialization.Serializable

/**
 * DTO для ответа с JWT токенами
 * 
 * TokenResponse используется для передачи JWT токенов
 * от сервера к клиенту после успешной аутентификации.
 * 
 * Особенности:
 * - Содержит access token и refresh token
 * - Access token используется для авторизации API запросов
 * - Refresh token используется для обновления access token
 * - Токены имеют ограниченное время жизни
 * - Автоматическая сериализация в JSON
 * 
 * @Serializable - аннотация для kotlinx.serialization
 * data class - класс данных в Kotlin с автоматическими методами
 */
@Serializable
data class TokenResponse(
    /**
     * Access Token (токен доступа)
     * 
     * val accessToken: String - неизменяемое свойство типа String
     * JWT токен для авторизации API запросов
     * 
     * Особенности access token:
     * - Короткое время жизни (обычно 15-60 минут)
     * - Содержит информацию о пользователе (userId)
     * - Передается в заголовке Authorization: Bearer <token>
     * - Используется для доступа к защищенным ресурсам
     */
    val accessToken: String,
    
    /**
     * Refresh Token (токен обновления)
     * 
     * val refreshToken: String - неизменяемое свойство типа String
     * JWT токен для обновления access token
     * 
     * Особенности refresh token:
     * - Длительное время жизни (обычно 7-30 дней)
     * - Хранится в базе данных для валидации
     * - Используется для получения нового access token
     * - Может быть отозван для принудительного выхода
     */
    val refreshToken: String
)
