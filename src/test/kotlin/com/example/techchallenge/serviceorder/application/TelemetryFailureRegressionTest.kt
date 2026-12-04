package com.example.techchallenge.serviceorder.application

import com.example.techchallenge.serviceorder.application.port.ServiceOrderRepository
import com.example.techchallenge.serviceorder.domain.model.ServiceOrder
import com.example.techchallenge.serviceorder.domain.model.ServiceOrderStatus
import com.example.techchallenge.serviceorder.domain.serviceOrder
import com.example.techchallenge.serviceorder.infrastructure.observability.MicrometerServiceOrderTelemetry
import com.example.techchallenge.shared.domain.ClockProvider
import com.example.techchallenge.shared.domain.CustomerId
import com.example.techchallenge.shared.domain.ServiceOrderId
import io.micrometer.core.instrument.Counter
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.Tag
import io.micrometer.core.instrument.Timer
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant

/**
 * Regressao T018: falha/indisponibilidade do registro de telemetria nao altera o
 * resultado transacional dos use cases. A cadeia real e use case -> adapter
 * Micrometer -> registry; o registry quebrado nao pode se propagar.
 */
class TelemetryFailureRegressionTest {

    private fun brokenRegistry() = object : SimpleMeterRegistry() {
        override fun counter(name: String, vararg tags: String): Counter =
            throw IllegalStateException("registry unavailable")
        override fun counter(name: String, tags: Iterable<Tag>): Counter =
            throw IllegalStateException("registry unavailable")
        override fun timer(name: String, vararg tags: String): Timer =
            throw IllegalStateException("registry unavailable")
        override fun timer(name: String, tags: Iterable<Tag>): Timer =
            throw IllegalStateException("registry unavailable")
    }

    private class FakeOrders(private var stored: ServiceOrder) : ServiceOrderRepository {
        override fun save(order: ServiceOrder): ServiceOrder {
            stored = order
            return order
        }

        override fun findById(id: ServiceOrderId): ServiceOrder? = stored
        override fun findByIdForUpdate(id: ServiceOrderId): ServiceOrder? = stored
        override fun findOwnedById(id: ServiceOrderId, customerId: CustomerId): ServiceOrder? = null
        override fun findByTrackingHash(id: ServiceOrderId, trackingTokenHash: String, now: Instant): ServiceOrder? = null
        override fun list(status: com.example.techchallenge.serviceorder.domain.model.ServiceOrderStatus?, page: Int, size: Int) = throw UnsupportedOperationException()
        override fun listOwned(customerId: CustomerId, status: com.example.techchallenge.serviceorder.domain.model.ServiceOrderStatus?, page: Int, size: Int) = throw UnsupportedOperationException()
        override fun listActive(page: Int, size: Int) = throw UnsupportedOperationException()
        override fun executionHistory(from: Instant, to: Instant) = throw UnsupportedOperationException()
    }

    @Test
    fun `finish transition persists and returns normally with broken telemetry registry`() {
        val base = Instant.parse("2026-08-31T12:00:00Z")
        val inExecution = serviceOrder(base)
            .startDiagnosis(base.plusSeconds(60), "tester")
            .requestApproval(emptyList(), base.plusSeconds(120), "tester")
        val approved = inExecution.approveQuotation(1, base.plusSeconds(180))
        val executing = approved.startExecution(emptySet(), base.plusSeconds(240), "tester")

        val orders = FakeOrders(executing)
        val telemetry = MicrometerServiceOrderTelemetry(brokenRegistry())
        val useCase = com.example.techchallenge.serviceorder.application.usecase.CompleteServiceOrder(
            orders,
            ClockProvider { base.plusSeconds(300) },
            ServiceOrderAuditLogger(),
            telemetry,
        )

        // se a telemetria quebrada se propagasse, esta chamada lancaria excecao e o teste falharia
        val finished = useCase.finish(executing.id, "tester")
        assertEquals(ServiceOrderStatus.FINISHED, finished.status)
        assertEquals(ServiceOrderStatus.FINISHED, orders.findById(executing.id)?.status)
    }
}
