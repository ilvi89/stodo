package ru.ilvi89.domain.usecase.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import org.mindrot.jbcrypt.BCrypt
import ru.ilvi89.domain.config.JwtConfig
import ru.ilvi89.domain.repository.RefreshTokenRepository
import ru.ilvi89.domain.repository.UserRepository
import java.util.*

data class TokenPair(
    val accessToken: String,
    val refreshToken: String
)

class LoginUseCase(
    private val userRepository: UserRepository,
    private val refreshTokenRepository: RefreshTokenRepository,
    private val jwtConfig: JwtConfig
) {
    suspend operator fun invoke(username: String, password: String): Result<TokenPair> {
        return try {
            // Find user
            val user = userRepository.findByUsername(username)
                ?: return Result.failure(IllegalArgumentException("Invalid credentials"))
            
            // Verify password
            if (!BCrypt.checkpw(password, user.passwordHash)) {
                return Result.failure(IllegalArgumentException("Invalid credentials"))
            }
            
            // Generate tokens
            val accessToken = generateAccessToken(user.id, user.username)
            val refreshToken = generateRefreshToken()
            val refreshTokenExpiresAt = (System.currentTimeMillis() + jwtConfig.refreshTokenExpiration).toString()
            
            // Store refresh token
            refreshTokenRepository.create(user.id, refreshToken, refreshTokenExpiresAt)
            
            Result.success(TokenPair(accessToken, refreshToken))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private fun generateAccessToken(userId: Int, username: String): String {
        return JWT.create()
            .withAudience(jwtConfig.audience)
            .withIssuer(jwtConfig.issuer)
            .withClaim("userId", userId)
            .withClaim("username", username)
            .withExpiresAt(Date(System.currentTimeMillis() + jwtConfig.accessTokenExpiration))
            .sign(Algorithm.HMAC256(jwtConfig.secret))
    }
    
    private fun generateRefreshToken(): String {
        return UUID.randomUUID().toString()
    }
}
