package ru.ilvi89.data.repository

import org.jetbrains.exposed.sql.insertAndGetId
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import ru.ilvi89.data.database.tables.Users
import ru.ilvi89.domain.model.User
import ru.ilvi89.domain.repository.UserRepository

/**
 * Реализация репозитория пользователей для PostgreSQL
 * 
 * PostgresUserRepository реализует интерфейс UserRepository и предоставляет
 * конкретную реализацию для работы с PostgreSQL базой данных через Exposed ORM.
 * 
 * Особенности реализации:
 * - Использует Exposed ORM для типобезопасных запросов
 * - Все операции выполняются в транзакциях
 * - Преобразование между доменными моделями и таблицами БД
 * - Обработка nullable результатов
 * 
 * Exposed ORM:
 * - Типобезопасные SQL запросы
 * - Автоматическая генерация SQL
 * - Поддержка транзакций
 * - DSL для работы с базой данных
 */
class PostgresUserRepository : UserRepository {

    /**
     * Создание нового пользователя в базе данных
     * 
     * @param username - имя пользователя
     * @param passwordHash - хеш пароля (BCrypt)
     * @return User - созданный пользователь с присвоенным ID
     * 
     * override suspend fun - переопределение метода интерфейса
     * suspend - асинхронная функция для работы с корутинами
     */
    override suspend fun create(username: String, passwordHash: String): User {
        // transaction {} - выполнение операций в транзакции
        // Гарантирует атомарность операций и целостность данных
        return transaction {
            // === ПОДГОТОВКА ДАННЫХ ===
            
            // System.currentTimeMillis() - текущее время в миллисекундах
            // Используется для установки времени создания
            val now = System.currentTimeMillis()
            
            // === ВСТАВКА В БАЗУ ДАННЫХ ===
            
            // Users.insertAndGetId {} - вставка записи и получение ID
            // insertAndGetId возвращает EntityId<Int>, поэтому нужен .value
            val id = Users.insertAndGetId {
                // it - ссылка на объект вставки
                // it[Users.username] - установка значения поля username
                it[Users.username] = username
                it[Users.passwordHash] = passwordHash
                it[Users.createdAt] = now
            }.value // .value - получение Int значения из EntityId

            // === СОЗДАНИЕ ДОМЕННОЙ МОДЕЛИ ===
            
            // Создание объекта User из данных базы
            // now.toString() - преобразование Long в String для доменной модели
            User(
                id = id,
                username = username,
                passwordHash = passwordHash,
                createdAt = now.toString()
            )
        }
    }

    /**
     * Поиск пользователя по имени
     * 
     * @param username - имя пользователя для поиска
     * @return User? - найденный пользователь или null если не найден
     */
    override suspend fun findByUsername(username: String): User? {
        return transaction {
            // === ВЫПОЛНЕНИЕ ЗАПРОСА ===
            
            // Users.selectAll() - выбор всех полей из таблицы Users
            // .where { } - добавление условия WHERE
            // Users.username eq username - условие равенства (eq = equals)
            // .singleOrNull() - получение одной записи или null
            Users.selectAll()
                .where { Users.username eq username }
                .singleOrNull()
                // ?.let {} - безопасный вызов, выполняется только если результат не null
                ?.let { row ->
                    // === ПРЕОБРАЗОВАНИЕ В ДОМЕННУЮ МОДЕЛЬ ===
                    
                    // row[Users.id] - получение значения поля из результата запроса
                    // .value - получение Int значения из EntityId
                    User(
                        id = row[Users.id].value,
                        username = row[Users.username],
                        passwordHash = row[Users.passwordHash],
                        createdAt = row[Users.createdAt].toString()
                    )
                }
        }
    }

    /**
     * Поиск пользователя по идентификатору
     * 
     * @param id - уникальный идентификатор пользователя
     * @return User? - найденный пользователь или null если не найден
     */
    override suspend fun findById(id: Int): User? {
        return transaction {
            // === ВЫПОЛНЕНИЕ ЗАПРОСА ===
            
            // Users.id eq id - поиск по первичному ключу
            // Обычно самый быстрый тип запроса благодаря индексу
            Users.selectAll()
                .where { Users.id eq id }
                .singleOrNull()
                ?.let { row ->
                    // === ПРЕОБРАЗОВАНИЕ В ДОМЕННУЮ МОДЕЛЬ ===
                    
                    User(
                        id = row[Users.id].value,
                        username = row[Users.username],
                        passwordHash = row[Users.passwordHash],
                        createdAt = row[Users.createdAt].toString()
                    )
                }
        }
    }

    /**
     * Проверка существования пользователя с указанным именем
     * 
     * @param username - имя пользователя для проверки
     * @return Boolean - true если пользователь существует, false если нет
     * 
     * Оптимизированная функция для проверки существования
     * Использует count() вместо загрузки полного объекта
     */
    override suspend fun existsByUsername(username: String): Boolean {
        return transaction {
            // === ВЫПОЛНЕНИЕ ЗАПРОСА ===
            
            // Users.selectAll() - выбор всех полей
            // .where { Users.username eq username } - условие поиска
            // .count() - подсчет количества найденных записей
            // > 0 - проверка, что найдена хотя бы одна запись
            Users.selectAll()
                .where { Users.username eq username }
                .count() > 0
        }
    }
}