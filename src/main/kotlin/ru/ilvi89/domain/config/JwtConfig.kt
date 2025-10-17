package ru.ilvi89.domain.config

data class JwtConfig(
    val secret: String,
    val issuer: String,
    val audience: String,
    val accessTokenExpiration: Long,
    val refreshTokenExpiration: Long
)
