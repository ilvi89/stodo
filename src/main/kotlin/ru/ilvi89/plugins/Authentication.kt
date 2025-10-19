package ru.ilvi89.plugins

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*
import org.koin.ktor.ext.inject
import ru.ilvi89.domain.config.JwtConfig

/**
 * Настройка JWT аутентификации в Ktor приложении
 * 
 * JWT (JSON Web Token) - это стандарт для создания токенов доступа,
 * которые содержат информацию о пользователе в зашифрованном виде
 * 
 * Аутентификация - это процесс проверки личности пользователя
 * В данном случае мы проверяем JWT токены, которые приходят в заголовке Authorization
 */
fun Application.configureAuthentication() {
    // val config: JwtConfig by inject() - получаем конфигурацию JWT из DI контейнера
    // by inject() - это делегат Koin для внедрения зависимостей
    // JwtConfig содержит секретный ключ, издателя, аудиторию и время жизни токенов
    val config: JwtConfig by inject()

    // install(Authentication) - устанавливаем плагин аутентификации
    install(Authentication) {
        // jwt("auth-jwt") - настраиваем JWT аутентификацию с именем "auth-jwt"
        // Имя используется для ссылки на этот тип аутентификации в маршрутах
        jwt("auth-jwt") {
            // realm - область аутентификации (обычно совпадает с issuer)
            // Используется в HTTP заголовках для указания области безопасности
            realm = config.issuer
            
            // verifier - настройка проверки JWT токенов
            // JWT.require() - создает builder для настройки проверки
            verifier(
                JWT
                    // Algorithm.HMAC256() - алгоритм подписи HMAC с SHA-256
                    // config.secret - секретный ключ для проверки подписи
                    .require(Algorithm.HMAC256(config.secret))
                    // withAudience() - проверяем, что токен предназначен для нашего приложения
                    .withAudience(config.audience)
                    // withIssuer() - проверяем, что токен создан нашим приложением
                    .withIssuer(config.issuer)
                    // build() - создает финальный verifier
                    .build()
            )
            
            // validate - функция для дополнительной проверки токена
            // { credential -> } - lambda с параметром credential (данные токена)
            validate { credential ->
                // credential.payload - полезная нагрузка токена (claims)
                // getClaim("username") - получаем claim с именем "username"
                // asString() - преобразуем в строку
                // != "" - проверяем, что username не пустой
                if (credential.payload.getClaim("username").asString() != "") {
                    // JWTPrincipal - создаем объект пользователя для Ktor
                    // credential.payload - передаем данные токена
                    JWTPrincipal(credential.payload)
                } else {
                    // null - возвращаем null если токен невалиден
                    // Ktor автоматически отклонит запрос
                    null
                }
            }
            
            // challenge - функция, которая вызывается при неудачной аутентификации
            // { _, _ -> } - lambda с двумя параметрами (call и cause), но мы их не используем
            challenge { _, _ ->
                // call.respond() - отправляем HTTP ответ клиенту
                // HttpStatusCode.Unauthorized - код 401 (неавторизован)
                // "Token is not valid or has expired" - сообщение об ошибке
                call.respond(HttpStatusCode.Unauthorized, "Token is not valid or has expired")
            }
        }
    }
}
