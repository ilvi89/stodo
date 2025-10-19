package ru.ilvi89.data.repository

import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.less
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insertAndGetId
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import ru.ilvi89.data.database.tables.RefreshTokens
import ru.ilvi89.domain.model.RefreshToken
import ru.ilvi89.domain.repository.RefreshTokenRepository

/**
 * Реализация репозитория refresh токенов для PostgreSQL
 * 
 * PostgresRefreshTokenRepository реализует интерфейс RefreshTokenRepository и предоставляет
 * конкретную реализацию для работы с refresh токенами в PostgreSQL базе данных.
 * 
 * Особенности работы с refresh токенами:
 * - Управление жизненным циклом токенов
 * - Проверка времени истечения
 * - Массовое удаление токенов
 * - Очистка истекших токенов
 * 
 * Безопасность:
 * - Уникальность токенов
 * - Автоматическая очистка истекших токенов
 * - Возможность отзыва всех токенов пользователя
 * - Защита от повторного использования
 */
class PostgresRefreshTokenRepository : RefreshTokenRepository {
    
    /**
     * Создание нового refresh токена
     * 
     * @param userId - идентификатор пользователя
     * @param token - уникальная строка токена
     * @param expiresAt - время истечения в миллисекундах (как строка)
     * @return RefreshToken - созданный токен с присвоенным ID
     */
    override suspend fun create(userId: Int, token: String, expiresAt: String): RefreshToken {
        return transaction {
            // === ПОДГОТОВКА ДАННЫХ ===
            
            // System.currentTimeMillis() - текущее время в миллисекундах
            val now = System.currentTimeMillis()
            
            // Безопасное преобразование строки в Long
            // toLongOrNull() - возвращает null если строка не является числом
            // ?: - elvis оператор для значения по умолчанию
            // 7 * 24 * 60 * 60 * 1000 - 7 дней в миллисекундах
            val expiresAtLong = expiresAt.toLongOrNull() ?: (now + 7 * 24 * 60 * 60 * 1000) // 7 days default
            
            // === ВСТАВКА В БАЗУ ДАННЫХ ===
            
            // RefreshTokens.insertAndGetId {} - вставка записи и получение ID
            val id = RefreshTokens.insertAndGetId {
                it[RefreshTokens.userId] = userId
                it[RefreshTokens.token] = token
                it[RefreshTokens.expiresAt] = expiresAtLong
                it[RefreshTokens.createdAt] = now
            }.value
            
            // === СОЗДАНИЕ ДОМЕННОЙ МОДЕЛИ ===
            
            // Создание объекта RefreshToken из данных базы
            RefreshToken(
                id = id,
                userId = userId,
                token = token,
                expiresAt = expiresAt, // Сохраняем оригинальную строку
                createdAt = now.toString()
            )
        }
    }
    
    /**
     * Поиск refresh токена по самому токену
     * 
     * @param token - строка токена для поиска
     * @return RefreshToken? - найденный токен или null если не найден
     */
    override suspend fun findByToken(token: String): RefreshToken? {
        return transaction {
            // === ВЫПОЛНЕНИЕ ЗАПРОСА ===
            
            // RefreshTokens.selectAll() - выбор всех полей из таблицы
            // .where { RefreshTokens.token eq token } - поиск по уникальному токену
            // .singleOrNull() - получение одной записи или null
            RefreshTokens.selectAll()
                .where { RefreshTokens.token eq token }
                .singleOrNull()
                ?.let { row ->
                    // === ПРЕОБРАЗОВАНИЕ В ДОМЕННУЮ МОДЕЛЬ ===
                    
                    RefreshToken(
                        id = row[RefreshTokens.id].value,
                        userId = row[RefreshTokens.userId],
                        token = row[RefreshTokens.token],
                        expiresAt = row[RefreshTokens.expiresAt].toString(),
                        createdAt = row[RefreshTokens.createdAt].toString()
                    )
                }
        }
    }
    
    /**
     * Удаление refresh токена по самому токену
     * 
     * @param token - строка токена для удаления
     * 
     * Используется при logout или обновлении access токена
     */
    override suspend fun deleteByToken(token: String) {
        transaction {
            // === УДАЛЕНИЕ ЗАПИСИ ===
            
            // RefreshTokens.deleteWhere {} - удаление записей по условию
            // RefreshTokens.token eq token - условие удаления по токену
            RefreshTokens.deleteWhere { RefreshTokens.token eq token }
        }
    }
    
    /**
     * Удаление всех refresh токенов пользователя
     * 
     * @param userId - идентификатор пользователя
     * 
     * Используется при смене пароля или подозрении на компрометацию
     */
    override suspend fun deleteByUserId(userId: Int) {
        transaction {
            // === МАССОВОЕ УДАЛЕНИЕ ===
            
            // Удаление всех токенов пользователя
            // RefreshTokens.userId eq userId - условие удаления по ID пользователя
            RefreshTokens.deleteWhere { RefreshTokens.userId eq userId }
        }
    }
    
    /**
     * Удаление всех истекших refresh токенов
     * 
     * Используется для периодической очистки и поддержания безопасности
     */
    override suspend fun deleteExpiredTokens() {
        transaction {
            // === ПОДГОТОВКА ДАННЫХ ===
            
            // System.currentTimeMillis() - текущее время
            val now = System.currentTimeMillis()
            
            // === УДАЛЕНИЕ ИСТЕКШИХ ТОКЕНОВ ===
            
            // RefreshTokens.expiresAt less now - условие для истекших токенов
            // less - оператор "меньше" в Exposed
            RefreshTokens.deleteWhere { RefreshTokens.expiresAt less now }
        }
    }
}