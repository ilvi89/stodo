package ru.ilvi89.presentation.dto.todo

import kotlinx.serialization.Serializable

/**
 * DTO для запроса создания нового элемента задачи
 * 
 * CreateTodoItemRequest используется для передачи данных
 * от клиента к серверу при создании нового элемента в списке задач.
 * 
 * Особенности:
 * - Содержит обязательное название и опциональное описание
 * - Поддержка nullable полей для опциональных данных
 * - Валидация выполняется в контроллере
 * - Автоматическая сериализация/десериализация JSON
 * 
 * @Serializable - аннотация для kotlinx.serialization
 * data class - класс данных в Kotlin с автоматическими методами
 */
@Serializable
data class CreateTodoItemRequest(
    /**
     * Название задачи
     * 
     * val title: String - неизменяемое свойство типа String
     * Обязательное поле для создания элемента задачи
     */
    val title: String,
    
    /**
     * Описание задачи
     * 
     * val description: String? - nullable свойство типа String
     * = null - значение по умолчанию (опциональное поле)
     * Может быть null, если описание не предоставлено
     */
    val description: String? = null
)
