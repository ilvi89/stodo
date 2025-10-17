package ru.ilvi89.presentation.controller

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.config.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import ru.ilvi89.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class AuthControllerTest {

    private fun testApplicationWithConfig(test: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        application {
            module()
        }
        environment {
            config = MapApplicationConfig().apply {
                put(
                    "database.url",
                    "jdbc:h2:mem:testdb_${System.currentTimeMillis()};DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
                )
                put("database.username", "sa")
                put("database.password", "")
                put("jwt.secret", "your-256-bit-secret-key-here-make-it-very-long-and-secure")
                put("jwt.issuer", "stodo-app")
                put("jwt.audience", "stodo-users")
                put("jwt.accessTokenExpiration", "900000")
                put("jwt.refreshTokenExpiration", "604800000")
            }
        }
        test()
    }

    @Test
    fun `test register user successfully`() = testApplicationWithConfig {
        val response = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"testuser","password":"testpass123"}""")
        }
        assertEquals(HttpStatusCode.Created, response.status)
        assertEquals("User registered successfully", response.bodyAsText())
    }

    @Test
    fun `test register user with invalid JSON`() = testApplicationWithConfig {
        val response = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"testuser"}""") // missing password
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertEquals("Invalid request format", response.bodyAsText())
    }

    @Test
    fun `test register user with empty username`() = testApplicationWithConfig {
        val response = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"","password":"testpass123"}""")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun `test register user with empty password`() = testApplicationWithConfig {
        val response = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"testuser","password":""}""")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun `test register duplicate user`() = testApplicationWithConfig {
        // First registration
        client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"duplicateuser","password":"testpass123"}""")
        }

        // Second registration with same username
        val response = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"duplicateuser","password":"testpass123"}""")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun `test login successfully`() = testApplicationWithConfig {
        // First register user
        client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"logintest","password":"testpass123"}""")
        }

        // Then login
        val response = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"logintest","password":"testpass123"}""")
        }
        assertEquals(HttpStatusCode.OK, response.status)

        val responseBody = response.bodyAsText()
        val json = Json.parseToJsonElement(responseBody).jsonObject
        assertNotNull(json["accessToken"])
        assertNotNull(json["refreshToken"])
    }

    @Test
    fun `test login with wrong password`() = testApplicationWithConfig {
        // First register user
        client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"wrongpasstest","password":"testpass123"}""")
        }

        // Then login with wrong password
        val response = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"wrongpasstest","password":"wrongpassword"}""")
        }
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun `test login with non-existent user`() = testApplicationWithConfig {
        val response = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"nonexistent","password":"testpass123"}""")
        }
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun `test login with invalid JSON`() = testApplicationWithConfig {
        val response = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"testuser"}""") // missing password
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertEquals("Invalid request format", response.bodyAsText())
    }

    @Test
    fun `test refresh token successfully`() = testApplicationWithConfig {
        // First register and login to get tokens
        val registerResponse = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"refreshtest","password":"testpass123"}""")
        }
        assertEquals(HttpStatusCode.Created, registerResponse.status)

        val loginResponse = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"refreshtest","password":"testpass123"}""")
        }
        assertEquals(HttpStatusCode.OK, loginResponse.status)

        val loginBody = loginResponse.bodyAsText()
        val loginJson = Json.parseToJsonElement(loginBody).jsonObject
        val refreshToken = loginJson["refreshToken"]?.jsonPrimitive?.content
        assertNotNull(refreshToken)

        // Use refresh token
        val response = client.post("/auth/refresh") {
            contentType(ContentType.Application.Json)
            setBody("""{"refreshToken":"$refreshToken"}""")
        }
        assertEquals(HttpStatusCode.OK, response.status)

        val responseBody = response.bodyAsText()
        val json = Json.parseToJsonElement(responseBody).jsonObject
        assertNotNull(json["accessToken"])
    }

    @Test
    fun `test refresh token with invalid token`() = testApplicationWithConfig {
        val response = client.post("/auth/refresh") {
            contentType(ContentType.Application.Json)
            setBody("""{"refreshToken":"invalid_token"}""")
        }
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun `test refresh token with invalid JSON`() = testApplicationWithConfig {
        val response = client.post("/auth/refresh") {
            contentType(ContentType.Application.Json)
            setBody("""{"invalid":"field"}""")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertEquals("Invalid request format", response.bodyAsText())
    }

    @Test
    fun `test refresh token with empty token`() = testApplicationWithConfig {
        val response = client.post("/auth/refresh") {
            contentType(ContentType.Application.Json)
            setBody("""{"refreshToken":""}""")
        }
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun `test register with special characters in username`() = testApplicationWithConfig {
        val response = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"test@user#123","password":"testpass123"}""")
        }
        assertEquals(HttpStatusCode.Created, response.status)
    }

    @Test
    fun `test register with very long username`() = testApplicationWithConfig {
        val longUsername = "a".repeat(1000)
        val response = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"$longUsername","password":"testpass123"}""")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun `test register with very long password`() = testApplicationWithConfig {
        val longPassword = "a".repeat(1000)
        val response = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"testuser","password":"$longPassword"}""")
        }
        assertEquals(HttpStatusCode.Created, response.status)
    }

    @Test
    fun `test login with empty username`() = testApplicationWithConfig {
        val response = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"","password":"testpass123"}""")
        }
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun `test login with empty password`() = testApplicationWithConfig {
        val response = client.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"testuser","password":""}""")
        }
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }
}
