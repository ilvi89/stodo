package ru.ilvi89.presentation.dto.todo

import kotlinx.serialization.Serializable

/**
 * DTO для запроса создания нового списка задач
 * 
 * CreateTodoListRequest используется для передачи данных
 * от клиента к серверу при создании нового списка задач.
 * 
 * Особенности:
 * - Содержит только необходимые данные для создания списка
 * - Валидация выполняется в контроллере
 * - Автоматическая сериализация/десериализация JSON
 * 
 * @Serializable - аннотация для kotlinx.serialization
 * data class - класс данных в Kotlin с автоматическими методами
 */
@Serializable
data class CreateTodoListRequest(
    /**
     * Название списка задач
     * 
     * val title: String - неизменяемое свойство типа String
     * Обязательное поле для создания списка
     */
    val title: String
)
