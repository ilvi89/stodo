package ru.ilvi89.data.repository

import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import ru.ilvi89.data.database.tables.TodoItems
import ru.ilvi89.domain.model.TodoItem
import ru.ilvi89.domain.repository.TodoItemRepository

class PostgresTodoItemRepository : TodoItemRepository {
    
    override suspend fun create(listId: Int, title: String, description: String?): TodoItem {
        return transaction {
            val now = System.currentTimeMillis()
            val id = TodoItems.insertAndGetId {
                it[TodoItems.listId] = listId
                it[TodoItems.title] = title
                it[TodoItems.description] = description
                it[TodoItems.completed] = false
                it[TodoItems.createdAt] = now
            }.value
            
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
    
    override suspend fun findByListId(listId: Int): List<TodoItem> {
        return transaction {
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
    
    override suspend fun findById(id: Int): TodoItem? {
        return transaction {
            TodoItems.select(TodoItems.id eq id)
                .singleOrNull()
                ?.let { row ->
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
    
    override suspend fun update(id: Int, title: String, description: String?, completed: Boolean): TodoItem? {
        return transaction {
            val updated = TodoItems.update({ TodoItems.id eq id }) {
                it[TodoItems.title] = title
                it[TodoItems.description] = description
                it[TodoItems.completed] = completed
            }
            
            if (updated > 0) {
                TodoItems.select(TodoItems.id eq id)
                    .single()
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
    
    override suspend fun delete(id: Int): Boolean {
        return transaction {
            TodoItems.deleteWhere { TodoItems.id eq id } > 0
        }
    }
    
    override suspend fun toggleCompleted(id: Int): TodoItem? {
        return transaction {
            val current = TodoItems.select(TodoItems.id eq id)
                .singleOrNull()
                ?: return@transaction null
            
            val newCompleted = !current[TodoItems.completed]
            val updated = TodoItems.update({ TodoItems.id eq id }) {
                it[TodoItems.completed] = newCompleted
            }
            
            if (updated > 0) {
                TodoItems.select(TodoItems.id eq id)
                    .single()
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