package ru.ilvi89.domain.usecase.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import org.mindrot.jbcrypt.BCrypt
import ru.ilvi89.domain.config.JwtConfig
import ru.ilvi89.domain.repository.RefreshTokenRepository
import ru.ilvi89.domain.repository.UserRepository
import java.util.*

/**
 * Пара токенов для аутентификации
 * 
 * data class - автоматически генерирует equals, hashCode, toString, copy
 * TokenPair содержит два токена, необходимых для JWT аутентификации:
 * - accessToken - короткоживущий токен для авторизации запросов
 * - refreshToken - долгоживущий токен для обновления access токена
 */
data class TokenPair(
    /**
     * Access токен для авторизации API запросов
     * String - JWT токен в закодированном виде
     * Содержит информацию о пользователе (userId, username)
     * Имеет короткое время жизни (обычно 15-60 минут)
     */
    val accessToken: String,
    
    /**
     * Refresh токен для обновления access токена
     * String - уникальная строка (обычно UUID)
     * Используется для получения новых access токенов
     * Имеет длинное время жизни (обычно 7-30 дней)
     */
    val refreshToken: String
)

/**
 * Use Case для аутентификации пользователя
 * 
 * LoginUseCase отвечает за:
 * - Проверку учетных данных пользователя
 * - Генерацию JWT токенов
 * - Создание refresh токена
 * - Возврат пары токенов для клиента
 * 
 * Процесс аутентификации:
 * 1. Поиск пользователя по имени
 * 2. Проверка пароля с помощью BCrypt
 * 3. Генерация access токена с данными пользователя
 * 4. Генерация уникального refresh токена
 * 5. Сохранение refresh токена в базе данных
 * 6. Возврат пары токенов клиенту
 */
class LoginUseCase(
    /**
     * Репозиторий для работы с пользователями
     * Используется для поиска пользователя по имени
     */
    private val userRepository: UserRepository,
    
    /**
     * Репозиторий для работы с refresh токенами
     * Используется для сохранения refresh токена
     */
    private val refreshTokenRepository: RefreshTokenRepository,
    
    /**
     * Конфигурация JWT
     * Содержит секретный ключ, издателя, аудиторию и времена жизни токенов
     */
    private val jwtConfig: JwtConfig
) {
    /**
     * Выполнение аутентификации пользователя
     * 
     * @param username - имя пользователя
     * @param password - пароль пользователя (в открытом виде)
     * @return Result<TokenPair> - результат с парой токенов или ошибкой
     * 
     * suspend operator fun invoke() - асинхронная функция-оператор
     * Result<TokenPair> - возвращает либо пару токенов, либо ошибку
     */
    suspend operator fun invoke(username: String, password: String): Result<TokenPair> {
        return try {
            // === ПОИСК ПОЛЬЗОВАТЕЛЯ ===
            
            // Поиск пользователя по имени
            // findByUsername() возвращает User? (nullable)
            // ?: - elvis оператор, возвращает значение справа если слева null
            val user = userRepository.findByUsername(username)
                ?: return Result.failure(IllegalArgumentException("Invalid credentials"))
            
            // === ПРОВЕРКА ПАРОЛЯ ===
            
            // Проверка пароля с помощью BCrypt
            // BCrypt.checkpw() - сравнивает пароль с хешем
            // ! - оператор отрицания в Kotlin
            if (!BCrypt.checkpw(password, user.passwordHash)) {
                return Result.failure(IllegalArgumentException("Invalid credentials"))
            }
            
            // === ГЕНЕРАЦИЯ ТОКЕНОВ ===
            
            // Генерация access токена с данными пользователя
            val accessToken = generateAccessToken(user.id, user.username)
            
            // Генерация уникального refresh токена
            val refreshToken = generateRefreshToken()
            
            // Вычисление времени истечения refresh токена
            // System.currentTimeMillis() - текущее время в миллисекундах
            // + jwtConfig.refreshTokenExpiration - добавляем время жизни
            // .toString() - преобразуем в строку для хранения
            val refreshTokenExpiresAt = (System.currentTimeMillis() + jwtConfig.refreshTokenExpiration).toString()
            
            // === СОХРАНЕНИЕ REFRESH ТОКЕНА ===
            
            // Сохранение refresh токена в базе данных
            refreshTokenRepository.create(user.id, refreshToken, refreshTokenExpiresAt)
            
            // Возврат успешного результата с парой токенов
            Result.success(TokenPair(accessToken, refreshToken))
        } catch (e: Exception) {
            // Обработка любых неожиданных исключений
            Result.failure(e)
        }
    }
    
    /**
     * Генерация JWT access токена
     * 
     * @param userId - идентификатор пользователя
     * @param username - имя пользователя
     * @return String - JWT токен в закодированном виде
     * 
     * private fun - приватная функция, доступна только внутри класса
     * JWT.create() - создает builder для JWT токена
     * 
     * Структура JWT токена:
     * - Header: алгоритм подписи (HMAC256)
     * - Payload: данные пользователя (userId, username, время истечения)
     * - Signature: подпись для проверки подлинности
     */
    private fun generateAccessToken(userId: Int, username: String): String {
        return JWT.create()
            // withAudience() - устанавливает аудиторию токена
            .withAudience(jwtConfig.audience)
            // withIssuer() - устанавливает издателя токена
            .withIssuer(jwtConfig.issuer)
            // withClaim() - добавляет пользовательские данные в токен
            .withClaim("userId", userId)
            .withClaim("username", username)
            // withExpiresAt() - устанавливает время истечения токена
            // Date() - создает объект даты из миллисекунд
            .withExpiresAt(Date(System.currentTimeMillis() + jwtConfig.accessTokenExpiration))
            // sign() - подписывает токен с помощью секретного ключа
            // Algorithm.HMAC256() - алгоритм подписи HMAC с SHA-256
            .sign(Algorithm.HMAC256(jwtConfig.secret))
    }
    
    /**
     * Генерация уникального refresh токена
     * 
     * @return String - уникальная строка (UUID)
     * 
     * UUID.randomUUID() - генерирует случайный UUID (Universally Unique Identifier)
     * UUID имеет формат: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
     * Вероятность коллизии практически равна нулю
     * .toString() - преобразует UUID в строку
     */
    private fun generateRefreshToken(): String {
        return UUID.randomUUID().toString()
    }
}
