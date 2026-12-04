package com.example.techchallenge.serviceorder.application.usecase

import com.example.techchallenge.serviceorder.application.lifecycleTransitioned
import com.example.techchallenge.serviceorder.application.port.ServiceOrderRepository
import com.example.techchallenge.serviceorder.application.port.ServiceOrderTelemetry
import com.example.techchallenge.shared.domain.ClockProvider
import com.example.techchallenge.shared.domain.ResourceNotFoundException
import com.example.techchallenge.shared.domain.ServiceOrderId
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AddAdditionalRepairs(
    private val orders: ServiceOrderRepository,
    private val createServiceOrder: CreateServiceOrder,
    private val clock: ClockProvider,
    private val telemetry: ServiceOrderTelemetry,
) {
    @Transactional
    fun execute(id: ServiceOrderId, items: List<RepairItemCommand>, actor: String): com.example.techchallenge.serviceorder.domain.model.ServiceOrder {
        val saved = orders.save(
            (orders.findByIdForUpdate(id) ?: throw ResourceNotFoundException("ServiceOrder not found"))
                .requestApproval(createServiceOrder.resolveItems(items, additionalRepair = true), clock.now(), actor),
        )
        telemetry.lifecycleTransitioned(saved)
        return saved
    }
}
