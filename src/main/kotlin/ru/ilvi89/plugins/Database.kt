package ru.ilvi89.plugins

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.server.application.Application
import io.ktor.server.application.log
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import org.koin.ktor.ext.inject
import ru.ilvi89.data.database.tables.*
import ru.ilvi89.data.database.DatabaseConfig

/**
 * Настройка подключения к базе данных PostgreSQL
 * 
 * Этот файл настраивает:
 * 1. HikariCP - пул соединений с базой данных
 * 2. Exposed ORM - для работы с базой данных
 * 3. Создание таблиц при запуске приложения
 * 
 * HikariCP - это быстрый и надежный пул соединений для Java/Kotlin
 * Exposed - это ORM (Object-Relational Mapping) библиотека для Kotlin
 */
fun Application.configureDatabase() {
    // val config: DatabaseConfig by inject() - получаем конфигурацию БД из DI контейнера
    // DatabaseConfig содержит URL, имя пользователя и пароль для подключения к PostgreSQL
    val config: DatabaseConfig by inject()
    
    // === НАСТРОЙКА HIKARICP ПУЛА СОЕДИНЕНИЙ ===
    // HikariConfig() - создаем конфигурацию для пула соединений
    // .apply {} - это scope function в Kotlin, которая позволяет настроить объект
    // Внутри блока apply мы можем обращаться к свойствам объекта напрямую
    val hikariConfig = HikariConfig().apply {
        // Основные параметры подключения к БД
        jdbcUrl = config.url          // URL подключения к PostgreSQL
        username = config.username    // Имя пользователя БД
        password = config.password    // Пароль пользователя БД
        
        // === ОПРЕДЕЛЕНИЕ ДРАЙВЕРА БД ===
        // when expression - это конструкция Kotlin для множественного выбора
        // Аналогична switch-case в других языках, но более мощная
        driverClassName = when {
            // config.url.startsWith() - проверяем, начинается ли URL с определенной строки
            config.url.startsWith("jdbc:h2:") -> "org.h2.Driver"           // H2 база данных
            config.url.startsWith("jdbc:postgresql:") -> "org.postgresql.Driver"  // PostgreSQL
            // else - ветка по умолчанию (если ни одно условие не выполнилось)
            else -> "org.postgresql.Driver"  // По умолчанию используем PostgreSQL
        }
        
        // === НАСТРОЙКИ ПУЛА СОЕДИНЕНИЙ ===
        // Эти параметры оптимизируют производительность и надежность
        
        maximumPoolSize = 10          // Максимальное количество соединений в пуле
        minimumIdle = 2               // Минимальное количество неактивных соединений
        connectionTimeout = 30000     // Таймаут ожидания соединения (30 секунд)
        idleTimeout = 600000          // Таймаут неактивного соединения (10 минут)
        maxLifetime = 1800000         // Максимальное время жизни соединения (30 минут)
        leakDetectionThreshold = 60000 // Порог для обнаружения утечек соединений (1 минута)
        
        // === ПРОВЕРКА СОЕДИНЕНИЙ ===
        connectionTestQuery = "SELECT 1"  // Простой запрос для проверки соединения
        validationTimeout = 5000          // Таймаут проверки соединения (5 секунд)
    }
    
    // HikariDataSource(hikariConfig) - создаем источник данных с нашей конфигурацией
    // DataSource - это интерфейс для получения соединений с БД
    val dataSource = HikariDataSource(hikariConfig)
    
    // === НАСТРОЙКА EXPOSED ORM ===
    // Database.connect() - подключаем Exposed к нашему источнику данных
    // Exposed будет использовать HikariCP для получения соединений
    Database.connect(dataSource)
    
    // === СОЗДАНИЕ ТАБЛИЦ БД ===
    // transaction {} - выполняем операции в транзакции БД
    // Транзакция гарантирует, что все операции выполнятся успешно или откатятся
    transaction {
        // SchemaUtils.create() - создает таблицы в БД на основе определений в коде
        // Перечисляем все таблицы, которые нужно создать:
        SchemaUtils.create(
            Users,          // Таблица пользователей
            TodoLists,      // Таблица списков задач
            TodoItems,      // Таблица элементов задач
            RefreshTokens,  // Таблица refresh токенов
            Permissions     // Таблица разрешений для списков
        )
    }
}