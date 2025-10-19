package ru.ilvi89.presentation.dto.todo

import kotlinx.serialization.Serializable

/**
 * DTO для ответа с данными списка задач
 * 
 * TodoListResponse используется для передачи данных списка
 * от сервера к клиенту в HTTP ответах.
 * 
 * Особенности:
 * - Содержит все необходимые данные для отображения списка
 * - Включает метаданные (ID, время создания, обновления)
 * - Информация о владельце списка
 * - Автоматическая сериализация в JSON
 * 
 * @Serializable - аннотация для kotlinx.serialization
 * data class - класс данных в Kotlin с автоматическими методами
 */
@Serializable
data class TodoListResponse(
    /**
     * Уникальный идентификатор списка
     * 
     * val id: Int - неизменяемое свойство типа Int
     * Автоинкрементный первичный ключ из базы данных
     */
    val id: Int,
    
    /**
     * Название списка задач
     * 
     * val title: String - неизменяемое свойство типа String
     * Отображаемое название списка
     */
    val title: String,
    
    /**
     * Идентификатор владельца списка
     * 
     * val ownerId: Int - неизменяемое свойство типа Int
     * Ссылка на пользователя, который создал список
     */
    val ownerId: Int,
    
    /**
     * Время создания списка
     * 
     * val createdAt: String - неизменяемое свойство типа String
     * Timestamp в строковом формате для JSON сериализации
     */
    val createdAt: String,
    
    /**
     * Время последнего обновления списка
     * 
     * val updatedAt: String - неизменяемое свойство типа String
     * Timestamp в строковом формате для JSON сериализации
     */
    val updatedAt: String
)
