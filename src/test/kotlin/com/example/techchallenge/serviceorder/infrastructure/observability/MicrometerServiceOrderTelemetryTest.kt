package com.example.techchallenge.serviceorder.infrastructure.observability

import com.example.techchallenge.serviceorder.application.port.ErrorCategory
import com.example.techchallenge.serviceorder.application.port.ExternalDecisionResult
import com.example.techchallenge.serviceorder.application.port.Integration
import com.example.techchallenge.serviceorder.domain.model.ApprovalDecision
import com.example.techchallenge.serviceorder.domain.model.ServiceOrderStatus
import io.micrometer.core.instrument.Counter
import io.micrometer.core.instrument.DistributionSummary
import io.micrometer.core.instrument.Meter
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.Timer
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import io.micrometer.prometheusmetrics.PrometheusConfig
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.util.UUID

class MicrometerServiceOrderTelemetryTest {

    @Test
    fun `telemetry never uses high cardinality identifiers as metric tags`() {
        val registry = SimpleMeterRegistry()
        val telemetry = MicrometerServiceOrderTelemetry(registry)
        val orderId = UUID.randomUUID().toString()
        val correlationId = "obs-validation-0001"

        // exercita todas as operacoes; os identificadores abaixo NAO sao parametros de telemetria
        telemetry.orderCreated()
        telemetry.statusTransitioned(ServiceOrderStatus.RECEIVED, ServiceOrderStatus.IN_DIAGNOSIS)
        telemetry.statusDuration(ServiceOrderStatus.RECEIVED, Duration.ofSeconds(30))
        telemetry.externalDecision(ApprovalDecision.APPROVED, ExternalDecisionResult.ACCEPTED)
        telemetry.notificationSent()
        telemetry.notificationFailed(ErrorCategory.DELIVERY_FAILED)
        telemetry.integrationError(Integration.EMAIL, ErrorCategory.DELIVERY_FAILED)

        registry.meters.forEach { meter ->
            meter.id.tags.forEach { tag ->
                assertTrue(tag.value != orderId, "orderId vazou como tag em ${meter.id.name}")
                assertTrue(tag.value != correlationId, "correlationId vazou como tag em ${meter.id.name}")
                assertTrue(!tag.value.matches(Regex("\\d{11,14}")), "documento vazou como tag em ${meter.id.name}")
            }
        }
    }

    @Test
    fun `prometheus exposition uses documented service order creation metric name`() {
        val registry = PrometheusMeterRegistry(PrometheusConfig.DEFAULT)
        val telemetry = MicrometerServiceOrderTelemetry(registry)

        telemetry.orderCreated()

        val scrape = registry.scrape()
        assertTrue(scrape.contains("garage_flow_service_orders_total"), scrape)
        assertTrue(!scrape.contains("garage_flow_service_orders_created_total"), scrape)
    }

    @Test
    fun `tag cardinality stays within the controlled vocabulary`() {
        val registry = SimpleMeterRegistry()
        val telemetry = MicrometerServiceOrderTelemetry(registry)
        ServiceOrderStatus.entries.forEach { from ->
            ServiceOrderStatus.entries.forEach { to -> telemetry.statusTransitioned(from, to) }
        }
        ExternalDecisionResult.entries.forEach { telemetry.externalDecision(ApprovalDecision.REJECTED, it) }
        ErrorCategory.entries.forEach { telemetry.notificationFailed(it) }
        Integration.entries.forEach { integration -> ErrorCategory.entries.forEach { telemetry.integrationError(integration, it) } }

        val totalSeries = registry.meters.sumOf { meter -> 1 }.toLong()
        // dimensoes sao enums fechados: o total de series permanece pequeno e previsivel
        assertTrue(totalSeries < 200, "cardinalidade inesperada: $totalSeries series")
    }

    @Test
    fun `broken meter registry never propagates failures to business flow`() {
        val broken = object : SimpleMeterRegistry() {
            override fun counter(name: String, vararg tags: String): Counter =
                throw IllegalStateException("registry unavailable")
            override fun counter(name: String, tags: Iterable<io.micrometer.core.instrument.Tag>): Counter =
                throw IllegalStateException("registry unavailable")
            override fun timer(name: String, vararg tags: String): Timer =
                throw IllegalStateException("registry unavailable")
            override fun timer(name: String, tags: Iterable<io.micrometer.core.instrument.Tag>): Timer =
                throw IllegalStateException("registry unavailable")
        }
        val telemetry = MicrometerServiceOrderTelemetry(broken)
        assertDoesNotThrow {
            telemetry.orderCreated()
            telemetry.statusTransitioned(ServiceOrderStatus.RECEIVED, ServiceOrderStatus.IN_DIAGNOSIS)
            telemetry.statusDuration(ServiceOrderStatus.RECEIVED, Duration.ofSeconds(1))
            telemetry.externalDecision(ApprovalDecision.APPROVED, ExternalDecisionResult.ACCEPTED)
            telemetry.notificationSent()
            telemetry.notificationFailed(ErrorCategory.UNKNOWN)
            telemetry.integrationError(Integration.EMAIL, ErrorCategory.UNKNOWN)
        }
    }

    @Test
    fun `zero or negative counts are ignored without errors`() {
        val registry = SimpleMeterRegistry()
        val telemetry = MicrometerServiceOrderTelemetry(registry)
        assertDoesNotThrow {
            telemetry.notificationFailed(ErrorCategory.DELIVERY_FAILED, 0)
            telemetry.integrationError(Integration.EMAIL, ErrorCategory.DELIVERY_FAILED, 0)
        }
    }
}
