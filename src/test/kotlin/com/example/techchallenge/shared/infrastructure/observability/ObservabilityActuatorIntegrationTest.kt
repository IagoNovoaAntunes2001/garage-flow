package com.example.techchallenge.shared.infrastructure.observability

import com.example.techchallenge.support.PostgreSqlIntegrationTest
import io.micrometer.core.instrument.MeterRegistry
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.resttestclient.TestRestTemplate
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate
import org.springframework.core.env.Environment
import org.springframework.http.HttpStatus
import org.springframework.test.context.TestPropertySource
import java.time.Duration

/**
 * Verifica a exposicao minima e o isolamento do canal interno de management:
 * - health e prometheus disponiveis na porta de management;
 * - endpoints operacionais ausentes do servidor publico principal;
 * - nenhum detalhe sensivel exposto.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@TestPropertySource(properties = ["management.server.port=0"])
class ObservabilityActuatorIntegrationTest : PostgreSqlIntegrationTest() {
    @Autowired private lateinit var restTemplate: TestRestTemplate
    @Autowired private lateinit var environment: Environment
    @Autowired private lateinit var meterRegistry: MeterRegistry

    private fun mainPort() = environment.getProperty("local.server.port")!!.toInt()
    private fun managementPort() = environment.getProperty("local.management.port")!!.toInt()

    @Test
    fun `management port is separate from the public server port`() {
        assertTrue(mainPort() != managementPort(), "portas deveriam ser distintas")
    }

    @Test
    fun `health is available on the management port without sensitive details`() {
        val response = restTemplate.getForEntity("http://localhost:${managementPort()}/actuator/health", String::class.java)
        assertTrue(response.statusCode == HttpStatus.OK, "health deveria responder 200 na porta de management")
        assertTrue(response.body!!.contains("UP"))
        assertFalse(response.body!!.contains("db"), "detalhes de componentes nao devem vazar")
        assertFalse(response.body!!.contains("password"), "segredos nao devem vazar")
    }

    @Test
    fun `prometheus endpoint exposes metrics only on the management port`() {
        meterRegistry.counter("observability.actuator.probe").increment()
        val response = restTemplate.getForEntity("http://localhost:${managementPort()}/actuator/prometheus", String::class.java)
        assertTrue(response.statusCode == HttpStatus.OK, "prometheus deveria responder 200 na porta de management: ${response.statusCode} body=${response.body?.take(200)}")
        assertTrue(response.body!!.contains("observability_actuator_probe_total"), "scrape deveria conter a metrica de probe")
    }

    @Test
    fun `timers expose histogram buckets required for percentile dashboards`() {
        meterRegistry.timer("garage.flow.service.order.status.duration", "status", "RECEIVED").record(Duration.ofSeconds(90))
        restTemplate.getForEntity("http://localhost:${mainPort()}/api/v1/admin/service-orders", String::class.java)

        val response = restTemplate.getForEntity("http://localhost:${managementPort()}/actuator/prometheus", String::class.java)

        assertTrue(response.statusCode == HttpStatus.OK)
        assertTrue(
            response.body!!.contains("garage_flow_service_order_status_duration_seconds_bucket"),
            "timer de OS deveria expor buckets para percentis agregáveis",
        )
        assertTrue(
            response.body!!.contains("http_server_requests_seconds_bucket"),
            "timer HTTP deveria expor buckets para percentis agregáveis",
        )
    }

    @Test
    fun `public server does not expose actuator endpoints`() {
        val health = restTemplate.getForEntity("http://localhost:${mainPort()}/actuator/health", String::class.java)
        val prometheus = restTemplate.getForEntity("http://localhost:${mainPort()}/actuator/prometheus", String::class.java)
        assertTrue(health.statusCode.is4xxClientError, "health nao pode existir na porta publica: ${health.statusCode}")
        assertTrue(prometheus.statusCode.is4xxClientError, "prometheus nao pode existir na porta publica: ${prometheus.statusCode}")
    }

    @Test
    fun `sensitive actuator endpoints are not exposed even on management port`() {
        listOf("env", "beans", "heapdump", "threaddump", "configprops", "loggers", "mappings").forEach { endpoint ->
            val response = restTemplate.getForEntity("http://localhost:${managementPort()}/actuator/$endpoint", String::class.java)
            assertTrue(
                response.statusCode == HttpStatus.NOT_FOUND || response.statusCode == HttpStatus.UNAUTHORIZED || response.statusCode == HttpStatus.FORBIDDEN,
                "endpoint sensivel /actuator/$endpoint nao pode estar exposto: ${response.statusCode}",
            )
        }
    }
}
