package ru.ilvi89.presentation.dto.auth

import kotlinx.serialization.Serializable

/**
 * DTO для ответа с новым access token
 * 
 * RefreshResponse используется для передачи нового access token
 * от сервера к клиенту после успешного обновления токена.
 * 
 * Особенности:
 * - Содержит только новый access token
 * - Refresh token не возвращается (остается тот же)
 * - Новый access token имеет свежее время жизни
 * - Автоматическая сериализация в JSON
 * 
 * @Serializable - аннотация для kotlinx.serialization
 * data class - класс данных в Kotlin с автоматическими методами
 */
@Serializable
data class RefreshResponse(
    /**
     * Новый Access Token (токен доступа)
     * 
     * val accessToken: String - неизменяемое свойство типа String
     * Новый JWT токен для авторизации API запросов
     * 
     * Особенности нового access token:
     * - Свежее время жизни (обычно 15-60 минут)
     * - Содержит актуальную информацию о пользователе
     * - Заменяет истекший или близкий к истечению access token
     * - Передается в заголовке Authorization: Bearer <token>
     */
    val accessToken: String
)
