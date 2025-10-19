package ru.ilvi89.data.repository

import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import ru.ilvi89.data.database.tables.Permissions
import ru.ilvi89.data.database.tables.TodoLists
import ru.ilvi89.domain.model.AccessLevel
import ru.ilvi89.domain.model.Permission
import ru.ilvi89.domain.model.TodoList
import ru.ilvi89.domain.repository.TodoListRepository

/**
 * Реализация репозитория списков задач для PostgreSQL
 * 
 * PostgresTodoListRepository реализует интерфейс TodoListRepository и предоставляет
 * конкретную реализацию для работы со списками задач в PostgreSQL базе данных.
 * 
 * Особенности реализации:
 * - Управление списками задач и системой разрешений
 * - Сложные запросы с JOIN операциями
 * - Каскадное удаление связанных данных
 * - Проверка прав доступа с учетом владения и разрешений
 * 
 * Система разрешений:
 * - Владелец списка имеет полные права
 * - Другие пользователи могут иметь READ или WRITE доступ
 * - Иерархия прав: WRITE включает READ
 * - Поддержка совместного использования списков
 */
class PostgresTodoListRepository : TodoListRepository {
    
    /**
     * Создание нового списка задач
     * 
     * @param title - название списка
     * @param ownerId - идентификатор владельца
     * @return TodoList - созданный список с присвоенным ID
     */
    override suspend fun create(title: String, ownerId: Int): TodoList {
        return transaction {
            // === ПОДГОТОВКА ДАННЫХ ===
            
            // System.currentTimeMillis() - текущее время в миллисекундах
            val now = System.currentTimeMillis()
            
            // === ВСТАВКА В БАЗУ ДАННЫХ ===
            
            // TodoLists.insertAndGetId {} - вставка записи и получение ID
            val id = TodoLists.insertAndGetId {
                it[TodoLists.title] = title
                it[TodoLists.ownerId] = ownerId
                it[TodoLists.createdAt] = now
                it[TodoLists.updatedAt] = now // При создании updatedAt = createdAt
            }.value
            
            // === СОЗДАНИЕ ДОМЕННОЙ МОДЕЛИ ===
            
            TodoList(
                id = id,
                title = title,
                ownerId = ownerId,
                createdAt = now.toString(),
                updatedAt = now.toString()
            )
        }
    }
    
    /**
     * Поиск списка по идентификатору
     * 
     * @param id - уникальный идентификатор списка
     * @return TodoList? - найденный список или null если не найден
     */
    override suspend fun findById(id: Int): TodoList? {
        return transaction {
            // === ВЫПОЛНЕНИЕ ЗАПРОСА ===
            
            // TodoLists.select() - выбор полей с условием
            // TodoLists.id eq id - поиск по первичному ключу
            // .singleOrNull() - получение одной записи или null
            TodoLists.select(TodoLists.id eq id)
                .singleOrNull()
                ?.let { row ->
                    // === ПРЕОБРАЗОВАНИЕ В ДОМЕННУЮ МОДЕЛЬ ===
                    
                    TodoList(
                        id = row[TodoLists.id].value,
                        title = row[TodoLists.title],
                        ownerId = row[TodoLists.ownerId],
                        createdAt = row[TodoLists.createdAt].toString(),
                        updatedAt = row[TodoLists.updatedAt].toString()
                    )
                }
        }
    }
    
    /**
     * Поиск всех списков, принадлежащих пользователю
     * 
     * @param ownerId - идентификатор владельца
     * @return List<TodoList> - список всех списков пользователя
     */
    override suspend fun findByOwnerId(ownerId: Int): List<TodoList> {
        return transaction {
            // === ВЫПОЛНЕНИЕ ЗАПРОСА ===
            
            // TodoLists.select() - выбор полей с условием
            // TodoLists.ownerId eq ownerId - поиск по владельцу
            // .map {} - преобразование каждой записи в доменную модель
            TodoLists.select(TodoLists.ownerId eq ownerId)
                .map { row ->
                    TodoList(
                        id = row[TodoLists.id].value,
                        title = row[TodoLists.title],
                        ownerId = row[TodoLists.ownerId],
                        createdAt = row[TodoLists.createdAt].toString(),
                        updatedAt = row[TodoLists.updatedAt].toString()
                    )
                }
        }
    }
    
    /**
     * Поиск всех списков, доступных пользователю
     * 
     * @param userId - идентификатор пользователя
     * @return List<TodoList> - список всех доступных списков
     * 
     * Включает как собственные списки, так и списки с предоставленными разрешениями
     */
    override suspend fun findByUserIdWithPermissions(userId: Int): List<TodoList> {
        return transaction {
            // === ПОЛУЧЕНИЕ СОБСТВЕННЫХ СПИСКОВ ===
            
            // TodoLists.selectAll() - выбор всех полей
            // .where { TodoLists.ownerId eq userId } - условие поиска по владельцу
            val ownedLists = TodoLists
                .selectAll()
                .where { TodoLists.ownerId eq userId}
                .map { row ->
                    TodoList(
                        id = row[TodoLists.id].value,
                        title = row[TodoLists.title],
                        ownerId = row[TodoLists.ownerId],
                        createdAt = row[TodoLists.createdAt].toString(),
                        updatedAt = row[TodoLists.updatedAt].toString()
                    )
                }
            
            // === ПОЛУЧЕНИЕ ОБЩИХ СПИСКОВ ===
            
            // (TodoLists innerJoin Permissions) - внутреннее соединение таблиц
            // innerJoin - возвращает только записи, которые есть в обеих таблицах
            // .select(Permissions.userId eq userId) - условие поиска по пользователю
            val sharedLists = (TodoLists innerJoin Permissions)
                .select(Permissions.userId eq userId)
                .map { row ->
                    TodoList(
                        id = row[TodoLists.id].value,
                        title = row[TodoLists.title],
                        ownerId = row[TodoLists.ownerId],
                        createdAt = row[TodoLists.createdAt].toString(),
                        updatedAt = row[TodoLists.updatedAt].toString()
                    )
                }
            
            // === ОБЪЕДИНЕНИЕ И УДАЛЕНИЕ ДУБЛИКАТОВ ===
            
            // (ownedLists + sharedLists) - объединение списков
            // .distinctBy { it.id } - удаление дубликатов по ID
            (ownedLists + sharedLists).distinctBy { it.id }
        }
    }
    
    /**
     * Обновление названия списка
     * 
     * @param id - идентификатор списка
     * @param title - новое название
     * @return TodoList? - обновленный список или null если не найден
     */
    override suspend fun update(id: Int, title: String): TodoList? {
        return transaction {
            // === ОБНОВЛЕНИЕ ЗАПИСИ ===
            
            // TodoLists.update() - обновление записей
            // { TodoLists.id eq id } - условие поиска записи для обновления
            // { it[...] = ... } - блок установки новых значений
            val updated = TodoLists.update({ TodoLists.id eq id }) {
                it[TodoLists.title] = title
                it[TodoLists.updatedAt] = System.currentTimeMillis()
            }
            
            // === ПРОВЕРКА УСПЕШНОСТИ И ВОЗВРАТ РЕЗУЛЬТАТА ===
            
            // updated > 0 - проверка, что была обновлена хотя бы одна запись
            if (updated > 0) {
                // Получение обновленной записи
                TodoLists.select(TodoLists.id eq id)
                    .single() // .single() - получение одной записи (гарантированно существует)
                    .let { row ->
                        TodoList(
                            id = row[TodoLists.id].value,
                            title = row[TodoLists.title],
                            ownerId = row[TodoLists.ownerId],
                            createdAt = row[TodoLists.createdAt].toString(),
                            updatedAt = row[TodoLists.updatedAt].toString()
                        )
                    }
            } else null
        }
    }
    
    /**
     * Удаление списка задач
     * 
     * @param id - идентификатор списка для удаления
     * @return Boolean - true если список удален, false если не найден
     * 
     * Выполняет каскадное удаление связанных данных
     */
    override suspend fun delete(id: Int): Boolean {
        return transaction {
            // === КАСКАДНОЕ УДАЛЕНИЕ ===
            
            // Удаление разрешений (foreign key constraint)
            // Permissions.deleteWhere {} - удаление записей по условию
            Permissions.deleteWhere { Permissions.listId eq id }
            
            // Удаление элементов списка (foreign key constraint)
            // Примечание: Это должно обрабатываться каскадным удалением или вручную
            // Пока предполагаем, что элементы удаляются отдельно
            
            // Удаление самого списка
            // TodoLists.deleteWhere {} - удаление записи списка
            // > 0 - проверка, что была удалена хотя бы одна запись
            TodoLists.deleteWhere { TodoLists.id eq id } > 0
        }
    }
    
    /**
     * Предоставление доступа к списку другому пользователю
     * 
     * @param listId - идентификатор списка
     * @param userId - идентификатор пользователя
     * @param accessLevel - уровень доступа
     * @return Permission - созданное разрешение
     */
    override suspend fun shareList(listId: Int, userId: Int, accessLevel: AccessLevel): Permission {
        return transaction {
            // === ПОДГОТОВКА ДАННЫХ ===
            
            val now = System.currentTimeMillis()
            
            // === СОЗДАНИЕ РАЗРЕШЕНИЯ ===
            
            // Permissions.insertAndGetId {} - вставка записи разрешения
            val id = Permissions.insertAndGetId {
                it[Permissions.listId] = listId
                it[Permissions.userId] = userId
                it[Permissions.accessLevel] = accessLevel.name // .name - получение строкового значения enum
                it[Permissions.sharedAt] = now
            }.value
            
            // === СОЗДАНИЕ ДОМЕННОЙ МОДЕЛИ ===
            
            Permission(
                id = id,
                listId = listId,
                userId = userId,
                accessLevel = accessLevel,
                sharedAt = now.toString()
            )
        }
    }
    
    /**
     * Получение всех разрешений для списка
     * 
     * @param listId - идентификатор списка
     * @return List<Permission> - список всех разрешений
     */
    override suspend fun getPermissions(listId: Int): List<Permission> {
        return transaction {
            // === ВЫПОЛНЕНИЕ ЗАПРОСА ===
            
            // Permissions.select() - выбор разрешений по списку
            // .map {} - преобразование каждой записи в доменную модель
            Permissions.select(Permissions.listId eq listId)
                .map { row ->
                    Permission(
                        id = row[Permissions.id].value,
                        listId = row[Permissions.listId],
                        userId = row[Permissions.userId],
                        // AccessLevel.valueOf() - преобразование строки в enum
                        accessLevel = AccessLevel.valueOf(row[Permissions.accessLevel]),
                        sharedAt = row[Permissions.sharedAt].toString()
                    )
                }
        }
    }
    
    /**
     * Проверка наличия разрешения у пользователя
     * 
     * @param userId - идентификатор пользователя
     * @param listId - идентификатор списка
     * @param requiredLevel - требуемый уровень доступа
     * @return Boolean - true если у пользователя есть требуемое разрешение
     * 
     * Проверяет права с учетом владения и предоставленных разрешений
     */
    override suspend fun hasPermission(userId: Int, listId: Int, requiredLevel: AccessLevel): Boolean {
        return transaction {
            // === ПРОВЕРКА ВЛАДЕНИЯ ===
            
            // TodoLists.select() - поиск списка с проверкой владельца
            // (TodoLists.id eq listId) and (TodoLists.ownerId eq userId) - составное условие
            // .count() > 0 - проверка, что найдена хотя бы одна запись
            val isOwner = TodoLists.select((TodoLists.id eq listId) and (TodoLists.ownerId eq userId)).count() > 0
            
            // Владелец имеет все права
            if (isOwner) return@transaction true
            
            // === ПРОВЕРКА ПРЕДОСТАВЛЕННЫХ РАЗРЕШЕНИЙ ===
            
            // Permissions.select() - поиск разрешений пользователя для списка
            // .map { AccessLevel.valueOf(it[Permissions.accessLevel]) } - преобразование в enum
            val userPermissions = Permissions.select((Permissions.listId eq listId) and (Permissions.userId eq userId))
                .map { AccessLevel.valueOf(it[Permissions.accessLevel]) }
            
            // === ПРОВЕРКА УРОВНЯ ДОСТУПА ===
            
            // when - выражение для проверки требуемого уровня
            when (requiredLevel) {
                // READ доступ: достаточно READ или WRITE разрешения
                AccessLevel.READ -> userPermissions.any { it == AccessLevel.READ || it == AccessLevel.WRITE }
                // WRITE доступ: требуется именно WRITE разрешение
                AccessLevel.WRITE -> userPermissions.any { it == AccessLevel.WRITE }
            }
        }
    }
}