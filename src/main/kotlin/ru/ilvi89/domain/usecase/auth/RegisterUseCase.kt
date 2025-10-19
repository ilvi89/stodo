package ru.ilvi89.domain.usecase.auth

import org.mindrot.jbcrypt.BCrypt
import ru.ilvi89.domain.repository.UserRepository

/**
 * Use Case для регистрации нового пользователя
 * 
 * Use Case Pattern - это паттерн Clean Architecture, который инкапсулирует
 * бизнес-логику приложения в отдельные классы. Каждый Use Case представляет
 * собой одну бизнес-операцию, которую может выполнить пользователь.
 * 
 * RegisterUseCase отвечает за:
 * - Валидацию входных данных
 * - Проверку уникальности имени пользователя
 * - Хеширование пароля
 * - Создание нового пользователя
 * 
 * Преимущества Use Case Pattern:
 * - Четкое разделение бизнес-логики
 * - Легкое тестирование
 * - Переиспользование логики
 * - Независимость от UI и инфраструктуры
 * 
 * operator fun invoke() - позволяет вызывать объект как функцию
 * Например: registerUseCase(username, password) вместо registerUseCase.invoke(username, password)
 */
class RegisterUseCase(
    /**
     * Репозиторий для работы с пользователями
     * private val - приватное неизменяемое свойство
     * Внедряется через конструктор (Dependency Injection)
     */
    private val userRepository: UserRepository
) {
    /**
     * Выполнение регистрации пользователя
     * 
     * @param username - имя пользователя для регистрации
     * @param password - пароль пользователя (в открытом виде)
     * @return Result<Unit> - результат операции (успех или ошибка)
     * 
     * suspend operator fun invoke() - асинхронная функция-оператор
     * operator fun - позволяет вызывать объект как функцию
     * suspend - корутина для асинхронных операций
     * 
     * Result<T> - тип для обработки успешных и неуспешных операций
     * Result.success() - успешный результат
     * Result.failure() - неуспешный результат с исключением
     * Unit - тип, означающий "нет возвращаемого значения"
     */
    suspend operator fun invoke(username: String, password: String): Result<Unit> {
        // try-catch блок для обработки исключений
        // Все исключения преобразуются в Result.failure()
        return try {
            // === ВАЛИДАЦИЯ ВХОДНЫХ ДАННЫХ ===
            
            // Проверка на пустые значения
            // isBlank() - проверяет, что строка пустая или содержит только пробелы
            // || - логический оператор ИЛИ в Kotlin
            if (username.isBlank() || password.isBlank()) {
                // return - досрочный выход из функции
                // IllegalArgumentException - исключение для неверных аргументов
                return Result.failure(IllegalArgumentException("Username and password cannot be empty"))
            }
            
            // Проверка длины имени пользователя
            // .length - свойство строки, возвращающее количество символов
            // && - логический оператор И в Kotlin
            if (username.length < 3 || username.length > 50) {
                return Result.failure(IllegalArgumentException("Username must be between 3 and 50 characters"))
            }
            
            // Проверка минимальной длины пароля
            if (password.length < 6) {
                return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
            }
            
            // === ПРОВЕРКА УНИКАЛЬНОСТИ ===
            
            // Проверка, не существует ли уже пользователь с таким именем
            // existsByUsername() - оптимизированная функция проверки существования
            if (userRepository.existsByUsername(username)) {
                return Result.failure(IllegalArgumentException("Username already exists"))
            }
            
            // === СОЗДАНИЕ ПОЛЬЗОВАТЕЛЯ ===
            
            // Хеширование пароля с помощью BCrypt
            // BCrypt.hashpw() - создает хеш пароля
            // BCrypt.gensalt() - генерирует случайную соль для хеширования
            // val - неизменяемая переменная в Kotlin
            val passwordHash = BCrypt.hashpw(password, BCrypt.gensalt())
            
            // Создание пользователя в базе данных
            // userRepository.create() - сохраняет пользователя и возвращает созданный объект
            userRepository.create(username, passwordHash)
            
            // Возврат успешного результата
            // Unit - означает, что операция выполнена успешно, но нет возвращаемых данных
            Result.success(Unit)
        } catch (e: Exception) {
            // Обработка любых неожиданных исключений
            // e - перехваченное исключение
            // Result.failure() - оборачивает исключение в Result
            Result.failure(e)
        }
    }
}
