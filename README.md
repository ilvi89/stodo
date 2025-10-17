# STODO - TODO Application with JWT Authentication

A modern TODO application built with Kotlin and Ktor, featuring JWT authentication, multi-user access control, and Clean Architecture.

## Features

- **JWT Authentication**: Short-lived access tokens (15 min) + long-lived refresh tokens (7 days)
- **Multi-user Support**: Users can create multiple TODO lists and share them with others
- **Permission System**: READ and WRITE access levels for shared lists
- **Clean Architecture**: Domain-driven design with clear separation of concerns
- **PostgreSQL Database**: Persistent storage with Exposed ORM
- **Dependency Injection**: Koin for clean dependency management

## Architecture

The application follows Clean Architecture principles:

```
src/main/kotlin/ru/ilvi89/
├── domain/           # Business logic and entities
│   ├── model/        # Domain entities
│   ├── repository/   # Repository interfaces
│   └── usecase/      # Business use cases
├── data/             # Data layer
│   ├── database/     # Database configuration and tables
│   └── repository/   # Repository implementations (PostgreSQL + In-Memory)
├── presentation/     # Presentation layer
│   ├── dto/          # Data transfer objects
│   └── routes/       # HTTP routes
└── plugins/          # Ktor plugins configuration
```

## API Endpoints

### Authentication

#### Register User
```http
POST /auth/register
Content-Type: application/json

{
  "username": "testuser",
  "password": "testpass"
}
```

#### Login
```http
POST /auth/login
Content-Type: application/json

{
  "username": "testuser",
  "password": "testpass"
}
```

Response:
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "720125ea-707a-4f3c-b937-f03c0697db42"
}
```

#### Refresh Token
```http
POST /auth/refresh
Content-Type: application/json

{
  "refreshToken": "720125ea-707a-4f3c-b937-f03c0697db42"
}
```

### TODO Lists (Requires Authentication)

#### Create List
```http
POST /lists
Authorization: Bearer YOUR_ACCESS_TOKEN
Content-Type: application/json

{
  "title": "My Todo List"
}
```

#### Get All Lists
```http
GET /lists
Authorization: Bearer YOUR_ACCESS_TOKEN
```

#### Get Specific List with Items
```http
GET /lists/{id}
Authorization: Bearer YOUR_ACCESS_TOKEN
```

#### Update List
```http
PUT /lists/{id}
Authorization: Bearer YOUR_ACCESS_TOKEN
Content-Type: application/json

{
  "title": "Updated List Title"
}
```

#### Delete List
```http
DELETE /lists/{id}
Authorization: Bearer YOUR_ACCESS_TOKEN
```

#### Share List
```http
POST /lists/{id}/share
Authorization: Bearer YOUR_ACCESS_TOKEN
Content-Type: application/json

{
  "userId": 2,
  "accessLevel": "READ"  // or "WRITE"
}
```

### TODO Items (Requires Authentication)

#### Create Item
```http
POST /lists/{id}/items
Authorization: Bearer YOUR_ACCESS_TOKEN
Content-Type: application/json

{
  "title": "Todo Item",
  "description": "Optional description"
}
```

#### Update Item
```http
PUT /lists/{id}/items/{itemId}
Authorization: Bearer YOUR_ACCESS_TOKEN
Content-Type: application/json

{
  "title": "Updated Item",
  "description": "Updated description"
}
```

#### Delete Item
```http
DELETE /lists/{id}/items/{itemId}
Authorization: Bearer YOUR_ACCESS_TOKEN
```

#### Toggle Item Completion
```http
PATCH /lists/{id}/items/{itemId}/toggle
Authorization: Bearer YOUR_ACCESS_TOKEN
```

## Building & Running

### Prerequisites
- Java 17+
- Gradle
- PostgreSQL 15+ (or Docker)

### Local Development

1. **Start PostgreSQL database:**
```bash
# Using Docker
docker-compose up postgres -d

# Or install PostgreSQL locally and create database:
# CREATE DATABASE stodo;
# CREATE USER stodo_user WITH PASSWORD 'stodo_password';
# GRANT ALL PRIVILEGES ON DATABASE stodo TO stodo_user;
```

2. **Build and run the application:**
```bash
# Build the project
./gradlew build

# Run the server
./gradlew run

# Run tests
./gradlew test
```

### Docker (Optional)

```bash
# Start PostgreSQL database
docker-compose up postgres -d

# Build and run with Docker
docker-compose up --build
```

## Configuration

The application configuration is in `src/main/resources/application.yaml`:

```yaml
ktor:
  deployment:
    port: 8080
    host: 0.0.0.0

jwt:
  secret: "your-256-bit-secret-key-here-make-it-very-long-and-secure"
  issuer: "stodo-app"
  audience: "stodo-users"
  accessTokenExpiration: 900000  # 15 minutes
  refreshTokenExpiration: 604800000  # 7 days
```

## Testing

Use the provided `test-api.http` file to test the API endpoints, or use tools like Postman or curl.

## Technology Stack

- **Kotlin** - Programming language
- **Ktor** - Web framework
- **JWT** - Authentication
- **BCrypt** - Password hashing
- **Clean Architecture** - Software architecture pattern
- **Koin** - Dependency injection
- **Exposed** - Kotlin SQL framework
- **HikariCP** - Database connection pooling

## Future Enhancements

- [x] PostgreSQL database integration
- [x] Dependency injection with Koin
- [ ] Rate limiting implementation
- [ ] Caching with Simple Cache
- [ ] Comprehensive error handling
- [ ] API documentation with OpenAPI
- [ ] Unit and integration tests
- [x] Docker containerization

