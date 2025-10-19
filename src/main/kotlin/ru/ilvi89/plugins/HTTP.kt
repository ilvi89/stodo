package ru.ilvi89.plugins

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.compression.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.request.uri
import io.ktor.server.response.*

/**
 * Настройка HTTP плагинов для Ktor приложения
 * 
 * Этот файл настраивает три важных HTTP плагина:
 * 1. CORS - для работы с браузерами
 * 2. Compression - для сжатия ответов
 * 3. StatusPages - для обработки ошибок
 */
fun Application.configureHTTP() {
    // === CORS (Cross-Origin Resource Sharing) ===
    // CORS позволяет браузерам делать запросы с одного домена на другой
    // Без CORS браузеры блокируют такие запросы по соображениям безопасности
    
    install(CORS) {
        // allowMethod() - разрешаем определенные HTTP методы
        // HttpMethod.Options - предварительный запрос (preflight request)
        // Браузеры автоматически отправляют OPTIONS запрос перед основным запросом
        allowMethod(HttpMethod.Options)
        
        // HttpMethod.Put - для обновления ресурсов
        allowMethod(HttpMethod.Put)
        
        // HttpMethod.Delete - для удаления ресурсов
        allowMethod(HttpMethod.Delete)
        
        // HttpMethod.Patch - для частичного обновления ресурсов
        allowMethod(HttpMethod.Patch)
        
        // allowHeader() - разрешаем определенные HTTP заголовки
        // HttpHeaders.Authorization - заголовок с JWT токеном для аутентификации
        allowHeader(HttpHeaders.Authorization)
        
        // HttpHeaders.ContentType - заголовок с типом контента (application/json)
        allowHeader(HttpHeaders.ContentType)
        
        // allowCredentials = true - разрешаем отправку cookies и авторизационных данных
        // Необходимо для работы с аутентификацией
        allowCredentials = true
        
        // anyHost() - разрешаем запросы с любого домена
        // ВНИМАНИЕ: В продакшене следует ограничить конкретными доменами
        // Например: allowHost("myapp.com") или allowHost("localhost:3000")
        anyHost() // @TODO: Don't do this in production if possible. Try to limit it.
    }
    
    // === СЖАТИЕ ОТВЕТОВ ===
    // Compression уменьшает размер HTTP ответов, что ускоряет загрузку
    
    install(Compression) {
        // gzip - популярный алгоритм сжатия
        gzip {
            // priority = 1.0 - приоритет алгоритма (чем меньше, тем выше приоритет)
            // gzip имеет высокий приоритет, так как он эффективен
            priority = 1.0
        }
        
        // deflate - альтернативный алгоритм сжатия
        deflate {
            // priority = 10.0 - более низкий приоритет чем у gzip
            priority = 10.0
            
            // minimumSize(1024) - сжимать только файлы больше 1KB
            // Мелкие файлы сжимать неэффективно
            minimumSize(1024) // condition
        }
    }
    
    // === ОБРАБОТКА ОШИБОК ===
    // StatusPages позволяет перехватывать и обрабатывать HTTP ошибки
    
    install(StatusPages) {
        // exception<Throwable> - перехватываем все исключения
        // { call, cause -> } - lambda с двумя параметрами:
        // call - объект запроса/ответа
        // cause - исключение, которое произошло
        exception<Throwable> { call, cause ->
            // print() - выводим стек вызовов в консоль для отладки
            // stackTraceToString() - преобразует стек в строку
            print(cause.stackTraceToString())
            
            // call.respond() - отправляем HTTP ответ клиенту
            // HttpStatusCode.InternalServerError - код 500 (внутренняя ошибка сервера)
            // String interpolation - встраиваем сообщение об ошибке в строку
            // ${cause.message} - получаем сообщение из исключения
            call.respond(HttpStatusCode.InternalServerError, "Internal server error: ${cause.message}")
        }
    }
}