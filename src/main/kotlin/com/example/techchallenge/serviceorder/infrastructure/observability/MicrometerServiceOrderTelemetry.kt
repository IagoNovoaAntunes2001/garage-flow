package com.example.techchallenge.serviceorder.infrastructure.observability

import com.example.techchallenge.serviceorder.application.port.ErrorCategory
import com.example.techchallenge.serviceorder.application.port.ExternalDecisionResult
import com.example.techchallenge.serviceorder.application.port.Integration
import com.example.techchallenge.serviceorder.application.port.ServiceOrderTelemetry
import com.example.techchallenge.serviceorder.domain.model.ApprovalDecision
import com.example.techchallenge.serviceorder.domain.model.ServiceOrderStatus
import io.micrometer.core.instrument.MeterRegistry
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.time.Duration

/**
 * Adapter Micrometer da telemetria de OS. Usa somente dimensões controladas de baixa
 * cardinalidade e nunca propaga falhas de instrumentação para o fluxo de negócio.
 *
 * Nomes em notação Micrometer: o registro Prometheus os expõe como
 * `garage_flow_*_total` (contadores) e `garage_flow_*_seconds` (timers).
 */
@Component
class MicrometerServiceOrderTelemetry(
    private val registry: MeterRegistry,
) : ServiceOrderTelemetry {
    override fun orderCreated() = safe("orderCreated") {
        registry.counter("garage.flow.service.orders").increment()
    }

    override fun statusTransitioned(fromStatus: ServiceOrderStatus, toStatus: ServiceOrderStatus) = safe("statusTransitioned") {
        registry.counter(
            "garage.flow.service.order.status.transitions",
            "from_status", fromStatus.name,
            "to_status", toStatus.name,
        ).increment()
    }

    override fun statusDuration(status: ServiceOrderStatus, duration: Duration) = safe("statusDuration") {
        if (!duration.isNegative) {
            registry.timer("garage.flow.service.order.status.duration", "status", status.name).record(duration)
        }
    }

    override fun externalDecision(decision: ApprovalDecision?, result: ExternalDecisionResult) = safe("externalDecision") {
        registry.counter(
            "garage.flow.service.order.external.decisions",
            "decision", decision?.name ?: "UNKNOWN",
            "result", result.tag,
        ).increment()
    }

    override fun notificationSent() = safe("notificationSent") {
        registry.counter("garage.flow.status.notifications.sent").increment()
    }

    override fun notificationFailed(errorType: ErrorCategory, count: Long) = safe("notificationFailed") {
        if (count > 0) {
            registry.counter("garage.flow.status.notifications.failed", "error_type", errorType.tag).increment(count.toDouble())
        }
    }

    override fun integrationError(integration: Integration, errorType: ErrorCategory, count: Long) = safe("integrationError") {
        if (count > 0) {
            registry.counter(
                "garage.flow.integration.errors",
                "integration", integration.tag,
                "error_type", errorType.tag,
            ).increment(count.toDouble())
        }
    }

    private inline fun safe(operation: String, block: () -> Unit) {
        try {
            block()
        } catch (exception: Exception) {
            logger.warn("Telemetry operation {} failed and was suppressed: {}", operation, exception.javaClass.simpleName)
        }
    }

    companion object {
        private val logger = LoggerFactory.getLogger(MicrometerServiceOrderTelemetry::class.java)
    }
}
