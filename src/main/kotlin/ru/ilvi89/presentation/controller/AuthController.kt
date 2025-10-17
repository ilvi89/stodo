package ru.ilvi89.presentation.controller

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import org.koin.core.component.KoinComponent
import ru.ilvi89.domain.usecase.auth.LoginUseCase
import ru.ilvi89.domain.usecase.auth.RefreshTokenUseCase
import ru.ilvi89.domain.usecase.auth.RegisterUseCase
import ru.ilvi89.presentation.dto.auth.*

class AuthController(
    private val registerUseCase: RegisterUseCase,
    private val loginUseCase: LoginUseCase,
    private val refreshTokenUseCase: RefreshTokenUseCase,
) : KoinComponent {


    suspend fun register(call: ApplicationCall) {
        try {
            val request = call.receive<RegisterRequest>()
            val result = registerUseCase(request.username, request.password)

            if (result.isSuccess) {
                call.respond(HttpStatusCode.Created, "User registered successfully")
            } else {
                call.respond(HttpStatusCode.BadRequest, result.exceptionOrNull()?.message ?: "Registration failed")
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest, "Invalid request format")
        }
    }

    suspend fun login(call: ApplicationCall) {
        try {
            val request = call.receive<LoginRequest>()
            val result = loginUseCase(request.username, request.password)

            if (result.isSuccess) {
                val tokenPair = result.getOrNull()!!
                call.respond(
                    HttpStatusCode.OK, TokenResponse(
                        accessToken = tokenPair.accessToken,
                        refreshToken = tokenPair.refreshToken
                    )
                )
            } else {
                call.respond(HttpStatusCode.Unauthorized, result.exceptionOrNull()?.message ?: "Login failed")
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest, "Invalid request format")
        }
    }

    suspend fun refresh(call: ApplicationCall) {
        try {
            val request = call.receive<RefreshRequest>()
            val result = refreshTokenUseCase(request.refreshToken)

            if (result.isSuccess) {
                val accessToken = result.getOrNull()!!
                call.respond(HttpStatusCode.OK, RefreshResponse(accessToken = accessToken))
            } else {
                call.respond(HttpStatusCode.Unauthorized, result.exceptionOrNull()?.message ?: "Token refresh failed")
            }
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest, "Invalid request format")
        }
    }
}
