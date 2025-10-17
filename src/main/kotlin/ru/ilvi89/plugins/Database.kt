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

fun Application.configureDatabase() {
    val config: DatabaseConfig by inject()
    
    // Configure HikariCP connection pool
    val hikariConfig = HikariConfig().apply {
        jdbcUrl = config.url
        username = config.username
        password = config.password
        
        // Determine driver based on URL
        driverClassName = when {
            config.url.startsWith("jdbc:h2:") -> "org.h2.Driver"
            config.url.startsWith("jdbc:postgresql:") -> "org.postgresql.Driver"
            else -> "org.postgresql.Driver"
        }
        
        // Connection pool settings
        maximumPoolSize = 10
        minimumIdle = 2
        connectionTimeout = 30000
        idleTimeout = 600000
        maxLifetime = 1800000
        leakDetectionThreshold = 60000
        
        // Connection validation
        connectionTestQuery = "SELECT 1"
        validationTimeout = 5000
    }
    
    val dataSource = HikariDataSource(hikariConfig)
    
    // Configure Exposed database connection
    Database.connect(dataSource)
    
    // Create database tables
    transaction {
        SchemaUtils.create(
            Users,
            TodoLists,
            TodoItems,
            RefreshTokens,
            Permissions
        )
    }
}