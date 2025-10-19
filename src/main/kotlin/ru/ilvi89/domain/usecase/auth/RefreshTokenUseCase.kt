package ru.ilvi89.domain.usecase.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import ru.ilvi89.domain.config.JwtConfig
import ru.ilvi89.domain.repository.RefreshTokenRepository
import ru.ilvi89.domain.repository.UserRepository
import java.util.*

/**
 * Use Case для обновления access токена с помощью refresh токена
 * 
 * RefreshTokenUseCase отвечает за:
 * - Проверку валидности refresh токена
 * - Проверку времени истечения токена
 * - Поиск пользователя по токену
 * - Генерацию нового access токена
 * - Очистку истекших токенов
 * 
 * Процесс обновления токена:
 * 1. Поиск refresh токена в базе данных
 * 2. Проверка времени истечения токена
 * 3. Поиск пользователя по userId из токена
 * 4. Генерация нового access токена
 * 5. Возврат нового access токена клиенту
 * 
 * Безопасность:
 * - Истекшие токены автоматически удаляются
 * - Проверка существования пользователя
 * - Валидация времени истечения
 */
class RefreshTokenUseCase(
    /**
     * Репозиторий для работы с пользователями
     * Используется для поиска пользователя по ID из refresh токена
     */
    private val userRepository: UserRepository,
    
    /**
     * Репозиторий для работы с refresh токенами
     * Используется для поиска и удаления токенов
     */
    private val refreshTokenRepository: RefreshTokenRepository,
    
    /**
     * Конфигурация JWT
     * Содержит параметры для генерации нового access токена
     */
    private val jwtConfig: JwtConfig
) {
    /**
     * Обновление access токена с помощью refresh токена
     * 
     * @param refreshToken - строка refresh токена от клиента
     * @return Result<String> - результат с новым access токеном или ошибкой
     * 
     * suspend operator fun invoke() - асинхронная функция-оператор
     * Result<String> - возвращает либо новый access токен, либо ошибку
     */
    suspend operator fun invoke(refreshToken: String): Result<String> {
        return try {
            // === ПОИСК REFRESH ТОКЕНА ===
            
            // Поиск refresh токена в базе данных
            // findByToken() возвращает RefreshToken? (nullable)
            // ?: - elvis оператор, возвращает значение справа если слева null
            val token = refreshTokenRepository.findByToken(refreshToken)
                ?: return Result.failure(IllegalArgumentException("Invalid refresh token"))
            
            // === ПРОВЕРКА ВРЕМЕНИ ИСТЕЧЕНИЯ ===
            
            // Проверка, не истек ли refresh токен
            // toLongOrNull() - безопасное преобразование строки в Long
            // Возвращает null если строка не является числом
            // ?: 0L - если преобразование не удалось, используем 0
            val expiresAt = token.expiresAt.toLongOrNull() ?: 0L
            
            // Сравнение времени истечения с текущим временем
            // System.currentTimeMillis() - текущее время в миллисекундах
            if (expiresAt < System.currentTimeMillis()) {
                // Удаление истекшего токена из базы данных
                refreshTokenRepository.deleteByToken(refreshToken)
                return Result.failure(IllegalArgumentException("Refresh token expired"))
            }
            
            // === ПОИСК ПОЛЬЗОВАТЕЛЯ ===
            
            // Поиск пользователя по ID из refresh токена
            // token.userId - ID пользователя, сохраненный в токене
            val user = userRepository.findById(token.userId)
                ?: return Result.failure(IllegalArgumentException("User not found"))
            
            // === ГЕНЕРАЦИЯ НОВОГО ACCESS ТОКЕНА ===
            
            // Генерация нового access токена с данными пользователя
            val accessToken = generateAccessToken(user.id, user.username)
            
            // Возврат успешного результата с новым access токеном
            Result.success(accessToken)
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
     * Аналогична generateAccessToken из LoginUseCase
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
}
