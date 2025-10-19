package ru.ilvi89.presentation.dto.auth

import kotlinx.serialization.Serializable

/**
 * DTO для запроса регистрации нового пользователя
 * 
 * RegisterRequest используется для передачи данных
 * от клиента к серверу при регистрации нового пользователя.
 * 
 * Особенности:
 * - Содержит имя пользователя и пароль
 * - Валидация выполняется в контроллере
 * - Пароль хешируется перед сохранением в базе данных
 * - Автоматическая сериализация/десериализация JSON
 * 
 * @Serializable - аннотация для kotlinx.serialization
 * data class - класс данных в Kotlin с автоматическими методами
 */
@Serializable
data class RegisterRequest(
    /**
     * Имя пользователя
     * 
     * val username: String - неизменяемое свойство типа String
     * Уникальное имя пользователя для входа в систему
     */
    val username: String,
    
    /**
     * Пароль пользователя
     * 
     * val password: String - неизменяемое свойство типа String
     * Пароль в открытом виде (будет хеширован на сервере)
     * Не должен передаваться в логах или ответах
     */
    val password: String
)
