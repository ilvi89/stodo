package ru.ilvi89.plugins

import io.ktor.server.application.*
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import ru.ilvi89.data.repository.PostgresRefreshTokenRepository
import ru.ilvi89.data.repository.PostgresTodoItemRepository
import ru.ilvi89.data.repository.PostgresTodoListRepository
import ru.ilvi89.data.repository.PostgresUserRepository
import ru.ilvi89.data.database.DatabaseConfig
import ru.ilvi89.domain.config.JwtConfig
import ru.ilvi89.domain.repository.RefreshTokenRepository
import ru.ilvi89.domain.repository.TodoItemRepository
import ru.ilvi89.domain.repository.TodoListRepository
import ru.ilvi89.domain.repository.UserRepository
import ru.ilvi89.domain.usecase.auth.LoginUseCase
import ru.ilvi89.domain.usecase.auth.RefreshTokenUseCase
import ru.ilvi89.domain.usecase.auth.RegisterUseCase
import ru.ilvi89.domain.usecase.todo.CreateTodoListUseCase
import ru.ilvi89.domain.usecase.todo.GetUserListsUseCase
import ru.ilvi89.domain.usecase.todo.ManageTodoItemsUseCase
import ru.ilvi89.domain.usecase.todo.ShareTodoListUseCase
import ru.ilvi89.presentation.controller.AuthController
import ru.ilvi89.presentation.controller.TodoController

fun Application.configureDependencyInjection() {
    val app = this
    install(Koin) {
        modules(appModule(app))
    }
}

fun appModule(application: Application) = module {
    // Application instance for configuration access
    single<Application> { application }

    // Configuration classes
    single<DatabaseConfig> {
        DatabaseConfig(
            url = application.environment.config.property("database.url").getString(),
            username = application.environment.config.property("database.username").getString(),
            password = application.environment.config.property("database.password").getString()
        )
    }

    single<JwtConfig> {
        JwtConfig(
            secret = application.environment.config.property("jwt.secret").getString(),
            issuer = application.environment.config.property("jwt.issuer").getString(),
            audience = application.environment.config.property("jwt.audience").getString(),
            accessTokenExpiration = application.environment.config.property("jwt.accessTokenExpiration").getString().toLong(),
            refreshTokenExpiration = application.environment.config.property("jwt.refreshTokenExpiration").getString().toLong()
        )
    }

    // Repository implementations
    single<UserRepository> { PostgresUserRepository() }
    single<TodoListRepository> { PostgresTodoListRepository() }
    single<TodoItemRepository> { PostgresTodoItemRepository() }
    single<RefreshTokenRepository> { PostgresRefreshTokenRepository() }

    // Use cases
    single<RegisterUseCase> { RegisterUseCase(get()) }
    single<LoginUseCase> { LoginUseCase(get(), get(), get<JwtConfig>()) }
    single<RefreshTokenUseCase> { RefreshTokenUseCase(get(), get(), get<JwtConfig>()) }
    single<CreateTodoListUseCase> { CreateTodoListUseCase(get()) }
    single<GetUserListsUseCase> { GetUserListsUseCase(get()) }
    single<ShareTodoListUseCase> { ShareTodoListUseCase(get()) }
    single<ManageTodoItemsUseCase> { ManageTodoItemsUseCase(get(), get()) }

    // Controllers
    single<AuthController> { AuthController(get(), get(), get()) }
    single<TodoController> { TodoController(get(), get(), get(), get(), get(), get()) }
}
