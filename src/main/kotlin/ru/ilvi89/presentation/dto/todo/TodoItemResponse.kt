package ru.ilvi89.presentation.dto.todo

import kotlinx.serialization.Serializable

/**
 * DTO для ответа с данными элемента задачи
 * 
 * TodoItemResponse используется для передачи данных элемента задачи
 * от сервера к клиенту в HTTP ответах.
 * 
 * Особенности:
 * - Содержит все необходимые данные для отображения элемента
 * - Включает метаданные (ID, время создания)
 * - Информация о родительском списке
 * - Статус выполнения задачи
 * - Поддержка nullable описания
 * - Автоматическая сериализация в JSON
 * 
 * @Serializable - аннотация для kotlinx.serialization
 * data class - класс данных в Kotlin с автоматическими методами
 */
@Serializable
data class TodoItemResponse(
    /**
     * Уникальный идентификатор элемента задачи
     * 
     * val id: Int - неизменяемое свойство типа Int
     * Автоинкрементный первичный ключ из базы данных
     */
    val id: Int,
    
    /**
     * Идентификатор родительского списка
     * 
     * val listId: Int - неизменяемое свойство типа Int
     * Ссылка на список, к которому принадлежит элемент
     */
    val listId: Int,
    
    /**
     * Название задачи
     * 
     * val title: String - неизменяемое свойство типа String
     * Отображаемое название задачи
     */
    val title: String,
    
    /**
     * Описание задачи
     * 
     * val description: String? - nullable свойство типа String
     * Может быть null, если описание не задано
     */
    val description: String?,
    
    /**
     * Статус выполнения задачи
     * 
     * val completed: Boolean - неизменяемое свойство типа Boolean
     * true - задача выполнена, false - не выполнена
     */
    val completed: Boolean,
    
    /**
     * Время создания элемента
     * 
     * val createdAt: String - неизменяемое свойство типа String
     * Timestamp в строковом формате для JSON сериализации
     */
    val createdAt: String
)
