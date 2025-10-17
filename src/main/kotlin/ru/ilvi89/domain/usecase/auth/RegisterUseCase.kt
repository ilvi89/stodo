package ru.ilvi89.domain.usecase.auth

import org.mindrot.jbcrypt.BCrypt
import ru.ilvi89.domain.repository.UserRepository

class RegisterUseCase(
    private val userRepository: UserRepository
) {
    suspend operator fun invoke(username: String, password: String): Result<Unit> {
        return try {
            // Validate input
            if (username.isBlank() || password.isBlank()) {
                return Result.failure(IllegalArgumentException("Username and password cannot be empty"))
            }
            
            if (username.length < 3 || username.length > 50) {
                return Result.failure(IllegalArgumentException("Username must be between 3 and 50 characters"))
            }
            
            if (password.length < 6) {
                return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
            }
            
            // Check if user already exists
            if (userRepository.existsByUsername(username)) {
                return Result.failure(IllegalArgumentException("Username already exists"))
            }
            
            // Hash password and create user
            val passwordHash = BCrypt.hashpw(password, BCrypt.gensalt())
            userRepository.create(username, passwordHash)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
