package ru.ilvi89.plugins

import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import kotlinx.serialization.json.Json

/**
 * Настройка сериализации JSON в Ktor приложении
 * 
 * Сериализация - это процесс преобразования объектов Kotlin в JSON формат
 * Десериализация - обратный процесс преобразования JSON в объекты Kotlin
 * 
 * ContentNegotiation - это плагин Ktor, который автоматически определяет
 * формат данных (JSON, XML и т.д.) на основе заголовков HTTP запроса
 * и автоматически преобразует данные между форматами
 */
fun Application.configureSerialization() {
    // install(ContentNegotiation) - устанавливаем плагин для согласования контента
    // Этот плагин позволяет Ktor автоматически обрабатывать различные форматы данных
    install(ContentNegotiation) {
        // json() - настраиваем обработку JSON формата
        // Json {} - создаем конфигурацию для JSON сериализации
        json(Json {
            // prettyPrint = true - форматирует JSON с отступами для читаемости
            // Полезно для отладки, но увеличивает размер ответа
            // Пример: {"name": "John", "age": 30} вместо {"name":"John","age":30}
            prettyPrint = true
            
            // isLenient = true - разрешает более гибкий парсинг JSON
            // Позволяет парсить JSON с дополнительными пробелами, комментариями
            // и другими нестандартными элементами без ошибок
            isLenient = true
            
            // ignoreUnknownKeys = true - игнорирует неизвестные поля в JSON
            // Если в JSON приходят поля, которых нет в Kotlin классе,
            // они будут проигнорированы вместо выброса исключения
            // Это полезно для обратной совместимости API
            ignoreUnknownKeys = true
        })
    }
}
