package com.example.techchallenge.serviceorder.application

import com.example.techchallenge.serviceorder.application.port.ErrorCategory
import com.example.techchallenge.serviceorder.application.port.ExternalDecisionResult
import com.example.techchallenge.serviceorder.application.port.Integration
import com.example.techchallenge.serviceorder.domain.model.ApprovalDecision
import com.example.techchallenge.serviceorder.domain.serviceOrder
import com.example.techchallenge.serviceorder.domain.model.ServiceOrderStatus
import com.example.techchallenge.serviceorder.infrastructure.observability.MicrometerServiceOrderTelemetry
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration

class ServiceOrderTelemetryTest {
    private val registry = SimpleMeterRegistry()
    private val telemetry = MicrometerServiceOrderTelemetry(registry)

    @Test
    fun `order creation increments created counter once per persisted order`() {
        telemetry.orderCreated()
        telemetry.orderCreated()
        assertEquals(2.0, registry.get("garage.flow.service.orders").counter().count())
    }

    @Test
    fun `status transition uses only enum status dimensions`() {
        telemetry.statusTransitioned(ServiceOrderStatus.RECEIVED, ServiceOrderStatus.IN_DIAGNOSIS)
        val counter = registry.get("garage.flow.service.order.status.transitions").counter()
        assertEquals(1.0, counter.count())
        val tags = counter.id.tags.associate { it.key to it.value }
        assertEquals(mapOf("from_status" to "RECEIVED", "to_status" to "IN_DIAGNOSIS"), tags)
    }

    @Test
    fun `status duration records timer with controlled status tag`() {
        telemetry.statusDuration(ServiceOrderStatus.IN_EXECUTION, Duration.ofMinutes(42))
        val timer = registry.get("garage.flow.service.order.status.duration").timer()
        assertEquals(1, timer.count())
        assertEquals(42.0 * 60, timer.totalTime(java.util.concurrent.TimeUnit.SECONDS), 0.001)
        assertEquals(listOf("status"), timer.id.tags.map { it.key })
    }

    @Test
    fun `negative duration is defensively ignored`() {
        telemetry.statusDuration(ServiceOrderStatus.FINISHED, Duration.ofSeconds(-5))
        assertTrue(registry.find("garage.flow.service.order.status.duration").timer() == null)
    }

    @Test
    fun `external decision records controlled decision and result`() {
        telemetry.externalDecision(ApprovalDecision.APPROVED, ExternalDecisionResult.ACCEPTED)
        telemetry.externalDecision(ApprovalDecision.REJECTED, ExternalDecisionResult.REJECTED_STALE)
        telemetry.externalDecision(null, ExternalDecisionResult.UNAUTHORIZED)
        val meters = registry.get("garage.flow.service.order.external.decisions").counters()
        assertEquals(3, meters.size)
        val accepted = registry.get("garage.flow.service.order.external.decisions")
            .tags("decision", "APPROVED", "result", "accepted").counter()
        assertEquals(1.0, accepted.count())
        val unauthorized = registry.get("garage.flow.service.order.external.decisions")
            .tags("decision", "UNKNOWN", "result", "unauthorized").counter()
        assertEquals(1.0, unauthorized.count())
    }

    @Test
    fun `notification counters follow the contract`() {
        telemetry.notificationSent()
        telemetry.notificationFailed(ErrorCategory.DELIVERY_FAILED)
        telemetry.notificationFailed(ErrorCategory.LEASE_EXPIRED, 3)
        assertEquals(1.0, registry.get("garage.flow.status.notifications.sent").counter().count())
        assertEquals(1.0, registry.get("garage.flow.status.notifications.failed").tag("error_type", "delivery_failed").counter().count())
        assertEquals(3.0, registry.get("garage.flow.status.notifications.failed").tag("error_type", "lease_expired").counter().count())
    }

    @Test
    fun `integration errors use controlled integration and category`() {
        telemetry.integrationError(Integration.EMAIL, ErrorCategory.DELIVERY_FAILED)
        val counter = registry.get("garage.flow.integration.errors").counter()
        assertEquals(1.0, counter.count())
        assertEquals(mapOf("integration" to "email", "error_type" to "delivery_failed"), counter.id.tags.associate { it.key to it.value })
    }

    @Test
    fun `lifecycle helper emits transition and duration from persisted history`() {
        val now = java.time.Instant.parse("2026-08-31T12:00:00Z")
        val order = serviceOrder(now)
        val diagnosed = order.startDiagnosis(now.plusSeconds(600), "tester")
        telemetry.lifecycleTransitioned(diagnosed)
        val transition = registry.get("garage.flow.service.order.status.transitions")
            .tags("from_status", "RECEIVED", "to_status", "IN_DIAGNOSIS").counter()
        assertEquals(1.0, transition.count())
        val timer = registry.get("garage.flow.service.order.status.duration").tag("status", "RECEIVED").timer()
        assertEquals(1, timer.count())
        assertEquals(600.0, timer.totalTime(java.util.concurrent.TimeUnit.SECONDS), 0.001)
    }

    @Test
    fun `lifecycle helper ignores creation entry as transition`() {
        val order = serviceOrder(java.time.Instant.parse("2026-08-31T12:00:00Z"))
        telemetry.lifecycleTransitioned(order)
        assertTrue(registry.find("garage.flow.service.order.status.transitions").counter() == null)
    }

    @Test
    fun `prometheus exposition names match the telemetry contract`() {
        telemetry.orderCreated()
        telemetry.statusTransitioned(ServiceOrderStatus.IN_EXECUTION, ServiceOrderStatus.FINISHED)
        telemetry.statusDuration(ServiceOrderStatus.FINISHED, Duration.ofSeconds(10))
        telemetry.externalDecision(ApprovalDecision.APPROVED, ExternalDecisionResult.ACCEPTED)
        telemetry.notificationSent()
        telemetry.notificationFailed(ErrorCategory.UNKNOWN)
        telemetry.integrationError(Integration.EMAIL, ErrorCategory.UNKNOWN)
        assertNotNull(registry.find("garage.flow.service.orders").meter())
        assertNotNull(registry.find("garage.flow.service.order.status.transitions").meter())
        assertNotNull(registry.find("garage.flow.service.order.status.duration").meter())
        assertNotNull(registry.find("garage.flow.service.order.external.decisions").meter())
        assertNotNull(registry.find("garage.flow.status.notifications.sent").meter())
        assertNotNull(registry.find("garage.flow.status.notifications.failed").meter())
        assertNotNull(registry.find("garage.flow.integration.errors").meter())
    }
}
