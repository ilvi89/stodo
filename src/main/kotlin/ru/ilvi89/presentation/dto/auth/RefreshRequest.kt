package ru.ilvi89.presentation.dto.auth

import kotlinx.serialization.Serializable

/**
 * DTO для запроса обновления access token
 * 
 * RefreshRequest используется для передачи refresh token
 * от клиента к серверу для получения нового access token.
 * 
 * Особенности:
 * - Содержит только refresh token
 * - Валидация refresh token выполняется в контроллере
 * - При успешной валидации возвращается новый access token
 * - Старый refresh token удаляется из базы данных
 * - Автоматическая сериализация/десериализация JSON
 * 
 * @Serializable - аннотация для kotlinx.serialization
 * data class - класс данных в Kotlin с автоматическими методами
 */
@Serializable
data class RefreshRequest(
    /**
     * Refresh Token (токен обновления)
     * 
     * val refreshToken: String - неизменяемое свойство типа String
     * JWT токен для обновления access token
     * 
     * Особенности refresh token:
     * - Должен быть валидным и не истекшим
     * - Должен существовать в базе данных
     * - После использования удаляется (одноразовый)
     * - При успешной валидации генерируется новый access token
     */
    val refreshToken: String
)
