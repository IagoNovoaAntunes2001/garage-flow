package com.example.techchallenge.serviceorder.application

import com.example.techchallenge.serviceorder.application.port.ErrorCategory
import com.example.techchallenge.serviceorder.application.port.ExternalDecisionResult
import com.example.techchallenge.serviceorder.application.port.Integration
import com.example.techchallenge.serviceorder.application.port.ServiceOrderTelemetry
import com.example.techchallenge.serviceorder.domain.model.ApprovalDecision
import com.example.techchallenge.serviceorder.domain.model.ServiceOrderStatus
import com.example.techchallenge.serviceorder.infrastructure.observability.MicrometerServiceOrderTelemetry
import io.micrometer.prometheusmetrics.PrometheusConfig
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import java.time.Duration
import kotlin.math.max

/**
 * Medição local opt-in do custo unitário do adapter de telemetria.
 *
 * Não é um benchmark JMH nem um gate de CI; serve para reproduzir a ordem de grandeza
 * documentada em docs/operations/observability-performance.md sem depender de rede,
 * Datadog ou serviços externos.
 */
class ObservabilityPerformanceMeasurementTest {

    @Test
    @EnabledIfEnvironmentVariable(named = "OBSERVABILITY_PERFORMANCE", matches = "true")
    fun `measure micrometer telemetry adapter overhead locally`() {
        val registry = PrometheusMeterRegistry(PrometheusConfig.DEFAULT)
        val micrometer = MicrometerServiceOrderTelemetry(registry)
        val noop = NoopServiceOrderTelemetry()

        repeat(WARMUP_BATCHES) {
            exercise(micrometer, OPERATIONS_PER_BATCH)
            exercise(noop, OPERATIONS_PER_BATCH)
        }

        val instrumentedSamples = mutableListOf<Double>()
        val noopSamples = mutableListOf<Double>()
        repeat(MEASUREMENT_BATCHES) {
            instrumentedSamples += measureNsPerOperation(micrometer)
            noopSamples += measureNsPerOperation(noop)
        }

        val instrumentedMedian = instrumentedSamples.sorted()[MEASUREMENT_BATCHES / 2]
        val noopMedian = noopSamples.sorted()[MEASUREMENT_BATCHES / 2]
        val overheadNsPerOperation = max(0.0, instrumentedMedian - noopMedian)
        registry.scrape()

        println(
            "OBSERVABILITY_PERF batches=$MEASUREMENT_BATCHES operationsPerBatch=$OPERATIONS_PER_BATCH " +
                "instrumentedNsPerOp=${"%.0f".format(instrumentedMedian)} " +
                "noopNsPerOp=${"%.0f".format(noopMedian)} " +
                "overheadNsPerOp=${"%.0f".format(overheadNsPerOperation)}",
        )
        assertTrue(instrumentedMedian.isFinite() && instrumentedMedian > 0.0)
        assertTrue(noopMedian.isFinite() && noopMedian > 0.0)
        assertTrue(overheadNsPerOperation.isFinite())
    }

    private fun measureNsPerOperation(telemetry: ServiceOrderTelemetry): Double {
        val started = System.nanoTime()
        exercise(telemetry, OPERATIONS_PER_BATCH)
        return (System.nanoTime() - started).toDouble() / (OPERATIONS_PER_BATCH * TELEMETRY_CALLS_PER_OPERATION)
    }

    private fun exercise(telemetry: ServiceOrderTelemetry, operations: Int) {
        repeat(operations) {
            telemetry.orderCreated()
            telemetry.statusTransitioned(ServiceOrderStatus.RECEIVED, ServiceOrderStatus.IN_DIAGNOSIS)
            telemetry.statusDuration(ServiceOrderStatus.RECEIVED, Duration.ofSeconds(90))
            telemetry.externalDecision(ApprovalDecision.APPROVED, ExternalDecisionResult.ACCEPTED)
            telemetry.notificationSent()
            telemetry.notificationFailed(ErrorCategory.DELIVERY_FAILED)
            telemetry.integrationError(Integration.EMAIL, ErrorCategory.DELIVERY_FAILED)
        }
    }

    private class NoopServiceOrderTelemetry : ServiceOrderTelemetry {
        private var operations: Long = 0

        override fun orderCreated() = touch()
        override fun statusTransitioned(fromStatus: ServiceOrderStatus, toStatus: ServiceOrderStatus) = touch()
        override fun statusDuration(status: ServiceOrderStatus, duration: Duration) = touch()
        override fun externalDecision(decision: ApprovalDecision?, result: ExternalDecisionResult) = touch()
        override fun notificationSent() = touch()
        override fun notificationFailed(errorType: ErrorCategory, count: Long) = touch()
        override fun integrationError(integration: Integration, errorType: ErrorCategory, count: Long) = touch()

        private fun touch() {
            operations += 1
        }
    }

    companion object {
        private const val WARMUP_BATCHES = 3
        private const val MEASUREMENT_BATCHES = 5
        private const val OPERATIONS_PER_BATCH = 2_000
        private const val TELEMETRY_CALLS_PER_OPERATION = 7
    }
}
