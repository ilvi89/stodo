package ru.ilvi89

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlin.test.Test
import kotlin.test.assertEquals

class ApplicationTest {

    @Test
    fun testAuthRegister() = testApplication {
        application {
            module()
        }
        val response = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody("""{"username":"testuser","password":"testpass"}""")
        }
        assertEquals(HttpStatusCode.Created, response.status)
    }

}
