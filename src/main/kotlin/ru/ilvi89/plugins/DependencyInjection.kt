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

/**
 * Настройка Dependency Injection с помощью Koin
 * 
 * Dependency Injection (DI) - это паттерн проектирования, который позволяет
 * автоматически внедрять зависимости в классы, вместо их создания внутри класса
 * 
 * Koin - это легковесная библиотека DI для Kotlin, которая использует DSL синтаксис
 * 
 * @param application - экземпляр Application для доступа к конфигурации
 */
fun Application.configureDependencyInjection() {
    // val app = this - сохраняем ссылку на текущий объект Application
    // this в Kotlin ссылается на текущий объект (в данном случае Application)
    val app = this
    
    // install(Koin) - устанавливаем плагин Koin в Ktor
    // install() - это метод Ktor для установки плагинов
    install(Koin) {
        // modules() - регистрируем модули Koin
        // appModule(app) - создаем модуль с передачей Application
        modules(appModule(app))
    }
}

/**
 * Создание модуля Koin с регистрацией всех зависимостей
 * 
 * module {} - это DSL функция Koin для создания модуля зависимостей
 * Внутри блока module мы регистрируем все классы, которые нужно внедрять
 * 
 * @param application - экземпляр Application для доступа к конфигурации
 * @return Module - модуль Koin с зарегистрированными зависимостями
 */
fun appModule(application: Application) = module {
    // Регистрация экземпляра Application как singleton
    // single<T> - создает единственный экземпляр объекта (singleton pattern)
    // <Application> - generic параметр, указывающий тип объекта
    // { application } - lambda выражение, которое возвращает объект
    single<Application> { application }

    // === КОНФИГУРАЦИОННЫЕ КЛАССЫ ===
    // Эти классы содержат настройки приложения из application.yaml
    
    // Регистрация DatabaseConfig
    single<DatabaseConfig> {
        // Создание DatabaseConfig с параметрами из конфигурации
        DatabaseConfig(
            // application.environment.config.property() - получение значения из конфигурации
            // .getString() - преобразование в строку
            // "database.url" - ключ из application.yaml
            url = application.environment.config.property("database.url").getString(),
            username = application.environment.config.property("database.username").getString(),
            password = application.environment.config.property("database.password").getString()
        )
    }

    // Регистрация JwtConfig
    single<JwtConfig> {
        JwtConfig(
            secret = application.environment.config.property("jwt.secret").getString(),
            issuer = application.environment.config.property("jwt.issuer").getString(),
            audience = application.environment.config.property("jwt.audience").getString(),
            // .toLong() - преобразование строки в Long число
            accessTokenExpiration = application.environment.config.property("jwt.accessTokenExpiration").getString().toLong(),
            refreshTokenExpiration = application.environment.config.property("jwt.refreshTokenExpiration").getString().toLong()
        )
    }

    // === РЕАЛИЗАЦИИ РЕПОЗИТОРИЕВ ===
    // Регистрируем конкретные реализации интерфейсов репозиториев
    
    // PostgresUserRepository() - создание экземпляра без параметров
    // Интерфейс UserRepository будет автоматически внедрен в классы, которые его требуют
    single<UserRepository> { PostgresUserRepository() }
    single<TodoListRepository> { PostgresTodoListRepository() }
    single<TodoItemRepository> { PostgresTodoItemRepository() }
    single<RefreshTokenRepository> { PostgresRefreshTokenRepository() }

    // === USE CASES (БИЗНЕС-ЛОГИКА) ===
    // get() - функция Koin для получения зарегистрированной зависимости
    // Koin автоматически найдет подходящий тип и внедрит его
    
    // RegisterUseCase(get()) - внедряем UserRepository
    single<RegisterUseCase> { RegisterUseCase(get()) }
    
    // LoginUseCase(get(), get(), get<JwtConfig>()) - внедряем 3 зависимости:
    // 1. UserRepository (автоматически по типу)
    // 2. RefreshTokenRepository (автоматически по типу)  
    // 3. JwtConfig (явно указываем тип через get<JwtConfig>())
    single<LoginUseCase> { LoginUseCase(get(), get(), get<JwtConfig>()) }
    single<RefreshTokenUseCase> { RefreshTokenUseCase(get(), get(), get<JwtConfig>()) }
    single<CreateTodoListUseCase> { CreateTodoListUseCase(get()) }
    single<GetUserListsUseCase> { GetUserListsUseCase(get()) }
    single<ShareTodoListUseCase> { ShareTodoListUseCase(get()) }
    
    // ManageTodoItemsUseCase(get(), get()) - внедряем 2 репозитория
    single<ManageTodoItemsUseCase> { ManageTodoItemsUseCase(get(), get()) }

    // === КОНТРОЛЛЕРЫ (ПРЕЗЕНТАЦИОННЫЙ СЛОЙ) ===
    // Контроллеры получают use cases через конструктор
    
    // AuthController(get(), get(), get()) - внедряем 3 use case:
    // RegisterUseCase, LoginUseCase, RefreshTokenUseCase
    single<AuthController> { AuthController(get(), get(), get()) }
    
    // TodoController получает 6 зависимостей:
    // TodoListRepository, TodoItemRepository, CreateTodoListUseCase,
    // GetUserListsUseCase, ShareTodoListUseCase, ManageTodoItemsUseCase
    single<TodoController> { TodoController(get(), get(), get(), get(), get(), get()) }
}
