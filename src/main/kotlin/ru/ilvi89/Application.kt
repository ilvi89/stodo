package ru.ilvi89

import io.ktor.server.application.*
import ru.ilvi89.plugins.*

/**
 * Точка входа в приложение
 * 
 * @param args - массив строк с аргументами командной строки
 * Array<String> - это тип данных в Kotlin для массива строк
 * В Kotlin массивы создаются с помощью Array<T> где T - тип элементов
 * 
 * Функция main - это стандартная точка входа в Kotlin приложения
 * Она должна быть объявлена как fun main(args: Array<String>)
 */
fun main(args: Array<String>) {
    // io.ktor.server.netty.EngineMain - это главный класс Ktor для запуска сервера
    // Netty - это асинхронный сетевой фреймворк, который использует Ktor
    // EngineMain.main(args) - запускает сервер с переданными аргументами
    // args передаются из командной строки при запуске приложения
    io.ktor.server.netty.EngineMain.main(args)
}

/**
 * Extension функция для настройки модуля приложения
 * 
 * fun Application.module() - это extension функция в Kotlin
 * Extension функции позволяют добавлять новые методы к существующим классам
 * В данном случае мы добавляем метод module() к классу Application
 * 
 * Application - это основной класс Ktor, который представляет веб-приложение
 * 
 * Порядок инициализации плагинов важен, так как они могут зависеть друг от друга:
 * 1. DependencyInjection - настройка DI контейнера (должен быть первым)
 * 2. Serialization - настройка сериализации JSON
 * 3. HTTP - настройка CORS, сжатия, обработки ошибок
 * 4. RateLimiting - настройка ограничения скорости запросов
 * 5. Authentication - настройка JWT аутентификации
 * 6. Database - настройка подключения к базе данных
 * 7. Routing - настройка маршрутов (должен быть последним)
 */
fun Application.module() {
    // configureDependencyInjection() - настройка Koin DI контейнера
    // Должен быть вызван первым, так как другие плагины могут зависеть от внедренных зависимостей
    configureDependencyInjection()
    
    // configureSerialization() - настройка JSON сериализации/десериализации
    // Позволяет автоматически преобразовывать JSON в Kotlin объекты и обратно
    configureSerialization()
    
    // configureHTTP() - настройка HTTP плагинов (CORS, сжатие, обработка ошибок)
    // CORS позволяет браузерам делать запросы с других доменов
    configureHTTP()
    
    // configureRateLimiting() - настройка ограничения скорости запросов
    // Защищает от DDoS атак и злоупотреблений
    configureRateLimiting()
    
    // configureAuthentication() - настройка JWT аутентификации
    // Должен быть настроен до Database, так как может использовать конфигурацию
    configureAuthentication()
    
    // configureDatabase() - настройка подключения к PostgreSQL
    // Создает таблицы и настраивает Exposed ORM
    configureDatabase()
    
    // configureRouting() - настройка HTTP маршрутов
    // Должен быть последним, так как использует все предыдущие настройки
    configureRouting()
}
