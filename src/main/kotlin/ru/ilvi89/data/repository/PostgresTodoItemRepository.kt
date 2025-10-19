package ru.ilvi89.data.repository

import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import ru.ilvi89.data.database.tables.TodoItems
import ru.ilvi89.domain.model.TodoItem
import ru.ilvi89.domain.repository.TodoItemRepository
import kotlin.apply
import kotlin.random.Random

/**
 * Реализация репозитория элементов задач для PostgreSQL
 * 
 * PostgresTodoItemRepository реализует интерфейс TodoItemRepository и предоставляет
 * конкретную реализацию для работы с элементами задач в PostgreSQL базе данных.
 * 
 * Особенности реализации:
 * - Управление отдельными задачами в списках
 * - Поддержка nullable описаний
 * - Управление статусом выполнения
 * - Сортировка по времени создания
 * - Переключение статуса выполнения
 * 
 * Связи с другими сущностями:
 * - Принадлежность к родительскому списку (listId)
 * - Наследование прав доступа от списка
 * - Каскадное удаление при удалении списка
 */
class PostgresTodoItemRepository : TodoItemRepository {
    
    /**
     * Создание нового элемента задачи
     * 
     * @param listId - идентификатор родительского списка
     * @param title - название задачи
     * @param description - описание задачи (может быть null)
     * @return TodoItem - созданный элемент с присвоенным ID
     */
    override suspend fun create(listId: Int, title: String, description: String?): TodoItem {
        return transaction {
            // === ПОДГОТОВКА ДАННЫХ ===
            
            // System.currentTimeMillis() - текущее время в миллисекундах
            val now = System.currentTimeMillis()
            
            // === ВСТАВКА В БАЗУ ДАННЫХ ===
            
            // TodoItems.insertAndGetId {} - вставка записи и получение ID
            val id = TodoItems.insertAndGetId {
                it[TodoItems.listId] = listId
                it[TodoItems.title] = title
                it[TodoItems.description] = description // Может быть null
                it[TodoItems.completed] = false // По умолчанию не выполнена
                it[TodoItems.createdAt] = now
            }.value
            
            // === СОЗДАНИЕ ДОМЕННОЙ МОДЕЛИ ===
            
            TodoItem(
                id = id,
                listId = listId,
                title = title,
                description = description,
                completed = false,
                createdAt = now.toString()
            )
        }
    }
    
    /**
     * Поиск всех задач в списке
     * 
     * @param listId - идентификатор списка
     * @return List<TodoItem> - список всех задач в указанном списке
     * 
     * Задачи сортируются по времени создания (от старых к новым)
     */
    override suspend fun findByListId(listId: Int): List<TodoItem> {
        return transaction {
            // === ВЫПОЛНЕНИЕ ЗАПРОСА ===
            
            // TodoItems.select() - выбор полей с условием
            // TodoItems.listId eq listId - поиск по родительскому списку
            // .orderBy() - сортировка результатов
            // TodoItems.createdAt to SortOrder.ASC - сортировка по времени создания (по возрастанию)
            // .map {} - преобразование каждой записи в доменную модель
            TodoItems.select(TodoItems.listId eq listId)
                .orderBy(TodoItems.createdAt to SortOrder.ASC)
                .map { row ->
                    TodoItem(
                        id = row[TodoItems.id].value,
                        listId = row[TodoItems.listId],
                        title = row[TodoItems.title],
                        description = row[TodoItems.description],
                        completed = row[TodoItems.completed],
                        createdAt = row[TodoItems.createdAt].toString()
                    )
                }
        }
    }
    
    /**
     * Поиск задачи по идентификатору
     * 
     * @param id - уникальный идентификатор задачи
     * @return TodoItem? - найденная задача или null если не найдена
     */
    override suspend fun findById(id: Int): TodoItem? {
        return transaction {
            // === ВЫПОЛНЕНИЕ ЗАПРОСА ===
            
            // TodoItems.select() - выбор полей с условием
            // TodoItems.id eq id - поиск по первичному ключу
            // .singleOrNull() - получение одной записи или null
            TodoItems.select(TodoItems.id eq id)
                .singleOrNull()
                ?.let { row ->
                    // === ПРЕОБРАЗОВАНИЕ В ДОМЕННУЮ МОДЕЛЬ ===
                    
                    TodoItem(
                        id = row[TodoItems.id].value,
                        listId = row[TodoItems.listId],
                        title = row[TodoItems.title],
                        description = row[TodoItems.description],
                        completed = row[TodoItems.completed],
                        createdAt = row[TodoItems.createdAt].toString()
                    )
                }
        }
    }
    
    /**
     * Обновление задачи
     * 
     * @param id - идентификатор задачи для обновления
     * @param title - новое название задачи
     * @param description - новое описание (может быть null)
     * @param completed - новый статус выполнения
     * @return TodoItem? - обновленная задача или null если не найдена
     */
    override suspend fun update(id: Int, title: String, description: String?, completed: Boolean): TodoItem? {
        return transaction {
            // === ОБНОВЛЕНИЕ ЗАПИСИ ===
            
            // TodoItems.update() - обновление записей
            // { TodoItems.id eq id } - условие поиска записи для обновления
            // { it[...] = ... } - блок установки новых значений
            val updated = TodoItems.update({ TodoItems.id eq id }) {
                it[TodoItems.title] = title
                it[TodoItems.description] = description
                it[TodoItems.completed] = completed
            }
            
            // === ПРОВЕРКА УСПЕШНОСТИ И ВОЗВРАТ РЕЗУЛЬТАТА ===
            
            // updated > 0 - проверка, что была обновлена хотя бы одна запись
            if (updated > 0) {
                // Получение обновленной записи
                TodoItems.select(TodoItems.id eq id)
                    .single() // .single() - получение одной записи (гарантированно существует)
                    .let { row ->
                        TodoItem(
                            id = row[TodoItems.id].value,
                            listId = row[TodoItems.listId],
                            title = row[TodoItems.title],
                            description = row[TodoItems.description],
                            completed = row[TodoItems.completed],
                            createdAt = row[TodoItems.createdAt].toString()
                        )
                    }
            } else null
        }
    }
    
    /**
     * Удаление задачи
     * 
     * @param id - идентификатор задачи для удаления
     * @return Boolean - true если задача удалена, false если не найдена
     */
    override suspend fun delete(id: Int): Boolean {
        return transaction {
            // === УДАЛЕНИЕ ЗАПИСИ ===
            
            // TodoItems.deleteWhere {} - удаление записи по условию
            // TodoItems.id eq id - условие удаления по ID
            // > 0 - проверка, что была удалена хотя бы одна запись
            TodoItems.deleteWhere { TodoItems.id eq id } > 0
        }
    }
    
    /**
     * Переключение статуса выполнения задачи
     * 
     * @param id - идентификатор задачи
     * @return TodoItem? - обновленная задача или null если не найдена
     * 
     * Удобная функция для быстрого изменения статуса:
     * - Если completed = false, устанавливает true
     * - Если completed = true, устанавливает false
     */
    override suspend fun toggleCompleted(id: Int): TodoItem? {
        return transaction {
            // === ПОЛУЧЕНИЕ ТЕКУЩЕГО СТАТУСА ===
            
            // TodoItems.select() - поиск текущей записи
            // .singleOrNull() - получение одной записи или null
            val current = TodoItems.select(TodoItems.id eq id)
                .singleOrNull()
                ?: return@transaction null // Если задача не найдена, возвращаем null
            
            // === ВЫЧИСЛЕНИЕ НОВОГО СТАТУСА ===
            
            // !current[TodoItems.completed] - инверсия текущего статуса
            // Если было true, станет false; если было false, станет true
            val newCompleted = !current[TodoItems.completed]
            
            // === ОБНОВЛЕНИЕ СТАТУСА ===
            
            // TodoItems.update() - обновление только поля completed
            val updated = TodoItems.update({ TodoItems.id eq id }) {
                it[TodoItems.completed] = newCompleted
            }
            
            // === ПРОВЕРКА УСПЕШНОСТИ И ВОЗВРАТ РЕЗУЛЬТАТА ===
            
            // updated > 0 - проверка, что была обновлена хотя бы одна запись
            if (updated > 0) {
                // Получение обновленной записи
                TodoItems.select(TodoItems.id eq id)
                    .single() // .single() - получение одной записи (гарантированно существует)
                    .let { row ->
                        TodoItem(
                            id = row[TodoItems.id].value,
                            listId = row[TodoItems.listId],
                            title = row[TodoItems.title],
                            description = row[TodoItems.description],
                            completed = row[TodoItems.completed],
                            createdAt = row[TodoItems.createdAt].toString()
                        )
                    }
            } else null
        }
    }
}
