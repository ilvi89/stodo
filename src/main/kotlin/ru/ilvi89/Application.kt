package ru.ilvi89

import io.ktor.server.application.*
import ru.ilvi89.plugins.*

fun main(args: Array<String>) {
    io.ktor.server.netty.EngineMain.main(args)
}

fun Application.module() {
    configureDependencyInjection()
    configureSerialization()
    configureHTTP()
    configureRateLimiting()
    configureAuthentication()
    configureDatabase()
    configureRouting()
}
