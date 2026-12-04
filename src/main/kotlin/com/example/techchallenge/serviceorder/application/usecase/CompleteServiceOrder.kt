package com.example.techchallenge.serviceorder.application.usecase

import com.example.techchallenge.serviceorder.application.ServiceOrderAuditLogger
import com.example.techchallenge.serviceorder.application.lifecycleTransitioned
import com.example.techchallenge.serviceorder.application.port.ServiceOrderRepository
import com.example.techchallenge.serviceorder.application.port.ServiceOrderTelemetry
import com.example.techchallenge.shared.domain.ClockProvider
import com.example.techchallenge.shared.domain.ResourceNotFoundException
import com.example.techchallenge.shared.domain.ServiceOrderId
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CompleteServiceOrder(
    private val orders: ServiceOrderRepository,
    private val clock: ClockProvider,
    private val audit: ServiceOrderAuditLogger,
    private val telemetry: ServiceOrderTelemetry,
) {
    @Transactional
    fun finish(id: ServiceOrderId, actor: String) = mutateWithTelemetry(id) { it.finish(clock.now(), actor).also { updated -> audit.lifecycle(id, it.status, updated.status) } }

    @Transactional
    fun deliver(id: ServiceOrderId, actor: String) = mutateWithTelemetry(id) { it.deliver(clock.now(), actor).also { updated -> audit.lifecycle(id, it.status, updated.status) } }

    private fun mutateWithTelemetry(id: ServiceOrderId, block: (com.example.techchallenge.serviceorder.domain.model.ServiceOrder) -> com.example.techchallenge.serviceorder.domain.model.ServiceOrder): com.example.techchallenge.serviceorder.domain.model.ServiceOrder {
        val saved = orders.save(block(orders.findByIdForUpdate(id) ?: throw ResourceNotFoundException("ServiceOrder not found")))
        telemetry.lifecycleTransitioned(saved)
        return saved
    }
}
