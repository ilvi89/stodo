package ru.ilvi89.domain.usecase.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import ru.ilvi89.domain.config.JwtConfig
import ru.ilvi89.domain.repository.RefreshTokenRepository
import ru.ilvi89.domain.repository.UserRepository
import java.util.*

class RefreshTokenUseCase(
    private val userRepository: UserRepository,
    private val refreshTokenRepository: RefreshTokenRepository,
    private val jwtConfig: JwtConfig
) {
    suspend operator fun invoke(refreshToken: String): Result<String> {
        return try {
            // Find refresh token
            val token = refreshTokenRepository.findByToken(refreshToken)
                ?: return Result.failure(IllegalArgumentException("Invalid refresh token"))
            
            // Check if token is expired
            val expiresAt = token.expiresAt.toLongOrNull() ?: 0L
            if (expiresAt < System.currentTimeMillis()) {
                refreshTokenRepository.deleteByToken(refreshToken)
                return Result.failure(IllegalArgumentException("Refresh token expired"))
            }
            
            // Find user
            val user = userRepository.findById(token.userId)
                ?: return Result.failure(IllegalArgumentException("User not found"))
            
            // Generate new access token
            val accessToken = generateAccessToken(user.id, user.username)
            
            Result.success(accessToken)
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
}
