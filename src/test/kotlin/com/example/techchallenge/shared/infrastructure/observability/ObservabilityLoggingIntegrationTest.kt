package com.example.techchallenge.shared.infrastructure.observability

import com.example.techchallenge.support.PostgreSqlIntegrationTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import tools.jackson.databind.ObjectMapper

@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension::class)
class ObservabilityLoggingIntegrationTest : PostgreSqlIntegrationTest() {
    @Autowired private lateinit var mockMvc: MockMvc

    @Test
    fun `http request log is structured JSON containing the propagated correlation id`(output: CapturedOutput) {
        val correlationId = "obs-test-correlation-001"
        mockMvc.get("/api/v1/admin/service-orders") {
            header(CorrelationIdFilter.HEADER_NAME, correlationId)
        }.andExpect {
            status { isUnauthorized() }
            header { string(CorrelationIdFilter.HEADER_NAME, correlationId) }
        }

        val httpRequestLines = output.out.lineSequence()
            .filter { it.contains("http_request") }
            .toList()
        assertTrue(httpRequestLines.isNotEmpty(), "log http_request nao encontrado na saida")

        val line = httpRequestLines.last { it.contains(correlationId) || true }
        val parsed = ObjectMapper().readTree(line)
        assertNotNull(parsed.get("@timestamp"), "log estruturado deve ter @timestamp")
        assertNotNull(parsed.get("level"))
        assertEquals(correlationId, parsed.get("correlationId")?.asString(), "correlationId deve estar presente no log estruturado")
        assertTrue(parsed.get("message")!!.asString().contains("http_request"))
        assertTrue(parsed.has("service"), "log deve conter tag service")
        assertTrue(parsed.has("env"), "log deve conter tag env")
        assertTrue(parsed.has("version"), "log deve conter tag version")
    }

    @Test
    fun `generated correlation id is returned and logged when header is absent`(output: CapturedOutput) {
        val response = mockMvc.get("/api/v1/admin/service-orders").andReturn().response
        val correlationId = response.getHeader(CorrelationIdFilter.HEADER_NAME)
        assertNotNull(correlationId, "resposta deve conter X-Correlation-ID gerado")
        assertTrue(correlationId!!.matches(Regex("^[A-Za-z0-9._-]{1,100}$")))

        val line = output.out.lineSequence().filter { it.contains("http_request") }.last()
        val parsed = ObjectMapper().readTree(line)
        assertEquals(correlationId, parsed.get("correlationId")?.asString())
    }

    @Test
    fun `invalid correlation id is replaced by a generated one`() {
        val response = mockMvc.get("/api/v1/admin/service-orders") {
            header(CorrelationIdFilter.HEADER_NAME, "invalid id with spaces and symbols ###")
        }.andReturn().response
        val correlationId = response.getHeader(CorrelationIdFilter.HEADER_NAME)
        assertTrue(correlationId != "invalid id with spaces and symbols ###")
        assertTrue(correlationId!!.matches(Regex("^[A-Za-z0-9._-]{1,100}$")))
    }

    @Test
    fun `http log does not leak sensitive data`(output: CapturedOutput) {
        mockMvc.get("/api/v1/tracking/service-orders/11122233344/extra") {
            header(CorrelationIdFilter.HEADER_NAME, "obs-privacy-001")
        }
        val line = output.out.lineSequence().filter { it.contains("obs-privacy-001") && it.contains("http_request") }.lastOrNull()
        assertNotNull(line)
        assertTrue(!line!!.contains("11122233344"), "documento nao pode aparecer no path do log: $line")
    }
}
