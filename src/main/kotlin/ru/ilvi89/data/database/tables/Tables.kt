package ru.ilvi89.data.database.tables

import org.jetbrains.exposed.dao.id.IntIdTable

/**
 * Определение таблиц базы данных с помощью Exposed ORM
 * 
 * Exposed ORM - это библиотека для работы с базами данных в Kotlin,
 * которая предоставляет DSL (Domain Specific Language) для определения
 * схемы базы данных и выполнения запросов.
 * 
 * IntIdTable - базовый класс для таблиц с автоинкрементным целочисленным ID
 * object - объявление объекта (singleton) в Kotlin
 * 
 * Особенности Exposed:
 * - Типобезопасные запросы
 * - Автоматическая генерация SQL
 * - Поддержка миграций
 * - Интеграция с различными СУБД
 */

/**
 * Таблица пользователей
 * 
 * object Users - объявление объекта таблицы
 * IntIdTable("users") - наследование от базового класса с именем таблицы
 * 
 * Поля таблицы:
 * - id - автоинкрементный первичный ключ (автоматически добавляется)
 * - username - уникальное имя пользователя
 * - passwordHash - хеш пароля (BCrypt)
 * - createdAt - время создания аккаунта
 */
object Users : IntIdTable("users") {
    /**
     * Имя пользователя
     * varchar("username", 50) - строковое поле с максимальной длиной 50 символов
     * uniqueIndex() - создает уникальный индекс для предотвращения дублирования
     */
    val username = varchar("username", 50).uniqueIndex()
    
    /**
     * Хеш пароля
     * varchar("password_hash", 255) - строковое поле для хранения BCrypt хеша
     * 255 символов достаточно для BCrypt хешей
     */
    val passwordHash = varchar("password_hash", 255)
    
    /**
     * Время создания аккаунта
     * long("created_at") - целочисленное поле для хранения timestamp в миллисекундах
     */
    val createdAt = long("created_at")
}

/**
 * Таблица списков задач
 * 
 * Связь с Users через ownerId (Foreign Key)
 * Содержит метаданные списка и информацию о владельце
 */
object TodoLists : IntIdTable("todo_lists") {
    /**
     * Название списка
     * varchar("title", 255) - строковое поле с максимальной длиной 255 символов
     */
    val title = varchar("title", 255)
    
    /**
     * Идентификатор владельца списка
     * integer("owner_id") - целочисленное поле
     * references(Users.id) - внешний ключ, ссылающийся на Users.id
     * Создает связь "многие к одному" (много списков у одного пользователя)
     */
    val ownerId = integer("owner_id").references(Users.id)
    
    /**
     * Время создания списка
     * long("created_at") - timestamp в миллисекундах
     */
    val createdAt = long("created_at")
    
    /**
     * Время последнего обновления списка
     * long("updated_at") - timestamp в миллисекундах
     * Обновляется при изменении названия списка
     */
    val updatedAt = long("updated_at")
}

/**
 * Таблица элементов задач
 * 
 * Связь с TodoLists через listId (Foreign Key)
 * Содержит отдельные задачи в списках
 */
object TodoItems : IntIdTable("todo_items") {
    /**
     * Идентификатор родительского списка
     * integer("list_id") - целочисленное поле
     * references(TodoLists.id) - внешний ключ, ссылающийся на TodoLists.id
     * Создает связь "многие к одному" (много задач в одном списке)
     */
    val listId = integer("list_id").references(TodoLists.id)
    
    /**
     * Название задачи
     * varchar("title", 255) - строковое поле с максимальной длиной 255 символов
     */
    val title = varchar("title", 255)
    
    /**
     * Описание задачи
     * text("description") - текстовое поле для длинного описания
     * nullable() - поле может быть null (описание необязательно)
     */
    val description = text("description").nullable()
    
    /**
     * Статус выполнения задачи
     * bool("completed") - логическое поле (true/false)
     * default(false) - значение по умолчанию false (не выполнена)
     */
    val completed = bool("completed").default(false)
    
    /**
     * Время создания задачи
     * long("created_at") - timestamp в миллисекундах
     */
    val createdAt = long("created_at")
}

/**
 * Таблица refresh токенов
 * 
 * Связь с Users через userId (Foreign Key)
 * Хранит долгоживущие токены для обновления access токенов
 */
object RefreshTokens : IntIdTable("refresh_tokens") {
    /**
     * Идентификатор пользователя
     * integer("user_id") - целочисленное поле
     * references(Users.id) - внешний ключ, ссылающийся на Users.id
     * Создает связь "многие к одному" (много токенов у одного пользователя)
     */
    val userId = integer("user_id").references(Users.id)
    
    /**
     * Сам refresh токен
     * varchar("token", 255) - строковое поле для хранения токена
     * uniqueIndex() - уникальный индекс, так как каждый токен должен быть уникальным
     */
    val token = varchar("token", 255).uniqueIndex()
    
    /**
     * Время истечения токена
     * long("expires_at") - timestamp в миллисекундах
     * Используется для проверки валидности токена
     */
    val expiresAt = long("expires_at")
    
    /**
     * Время создания токена
     * long("created_at") - timestamp в миллисекундах
     * Используется для аудита и отслеживания
     */
    val createdAt = long("created_at")
}

/**
 * Таблица разрешений на доступ к спискам
 * 
 * Связи с Users и TodoLists через userId и listId (Foreign Keys)
 * Реализует систему разрешений для совместного использования списков
 */
object Permissions : IntIdTable("permissions") {
    /**
     * Идентификатор списка задач
     * integer("list_id") - целочисленное поле
     * references(TodoLists.id) - внешний ключ, ссылающийся на TodoLists.id
     */
    val listId = integer("list_id").references(TodoLists.id)
    
    /**
     * Идентификатор пользователя
     * integer("user_id") - целочисленное поле
     * references(Users.id) - внешний ключ, ссылающийся на Users.id
     */
    val userId = integer("user_id").references(Users.id)
    
    /**
     * Уровень доступа
     * varchar("access_level", 10) - строковое поле для хранения уровня доступа
     * Возможные значения: "READ" или "WRITE"
     * 10 символов достаточно для хранения этих значений
     */
    val accessLevel = varchar("access_level", 10) // READ or WRITE
    
    /**
     * Время предоставления доступа
     * long("shared_at") - timestamp в миллисекундах
     * Используется для аудита и отслеживания истории доступа
     */
    val sharedAt = long("shared_at")
}