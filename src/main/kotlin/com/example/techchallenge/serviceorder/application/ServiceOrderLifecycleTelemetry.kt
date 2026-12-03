package com.example.techchallenge.serviceorder.application

import com.example.techchallenge.serviceorder.application.port.ServiceOrderTelemetry
import com.example.techchallenge.serviceorder.domain.model.ServiceOrder
import java.time.Duration

/**
 * Emite transição e duração de status a partir do histórico persistido da OS.
 * Deve ser chamada somente após a persistência confirmada da mutação.
 *
 * A duração em um status é a diferença entre a entrada nesse status e a transição
 * de saída, conforme o contrato de telemetria. A criação (fromStatus nulo) não é
 * uma transição e não gera duração.
 */
fun ServiceOrderTelemetry.lifecycleTransitioned(order: ServiceOrder) {
    val history = order.statusHistory
    val last = history.lastOrNull() ?: return
    val from = last.fromStatus ?: return
    statusTransitioned(from, last.toStatus)
    if (history.size >= 2) {
        val enteredAt = history[history.size - 2].occurredAt
        statusDuration(from, Duration.between(enteredAt, last.occurredAt))
    }
}
