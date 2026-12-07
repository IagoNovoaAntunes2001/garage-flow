package com.example.techchallenge.serviceorder.application.port

import com.example.techchallenge.serviceorder.domain.model.ApprovalDecision
import com.example.techchallenge.serviceorder.domain.model.ServiceOrderStatus
import java.time.Duration

/**
 * Porta de telemetria de negócio do ciclo de ordens de serviço.
 *
 * Regras do contrato (specs/003-observabilidade-datadog):
 * - implementações nunca podem lançar exceção para o fluxo de negócio;
 * - dimensões são enums controlados de baixa cardinalidade — nunca IDs de OS,
 *   correlação, documentos, e-mails ou dados pessoais;
 * - emissões acontecem somente após persistência confirmada da operação.
 */
interface ServiceOrderTelemetry {
    /** Após persistir a criação válida da OS. */
    fun orderCreated()

    /** Após persistir uma transição de status confirmada. Criação não é transição. */
    fun statusTransitioned(fromStatus: ServiceOrderStatus, toStatus: ServiceOrderStatus)

    /** Ao sair de um status, com a duração calculada a partir do histórico persistido. */
    fun statusDuration(status: ServiceOrderStatus, duration: Duration)

    /** Após processar/rejeitar decisão externa com resultado classificado. */
    fun externalDecision(decision: ApprovalDecision?, result: ExternalDecisionResult)

    /** Após envio confirmado pelo adaptador de notificação. */
    fun notificationSent()

    /** Após falha classificada de notificação ou esgotamento de tentativas. */
    fun notificationFailed(errorType: ErrorCategory, count: Long = 1)

    /** Após falha operacional relevante de integração externa. */
    fun integrationError(integration: Integration, errorType: ErrorCategory, count: Long = 1)
}

enum class ExternalDecisionResult(val tag: String) {
    ACCEPTED("accepted"),
    DUPLICATE("duplicate"),
    REJECTED_INVALID("rejected_invalid"),
    REJECTED_STALE("rejected_stale"),
    REJECTED_CONFLICT("rejected_conflict"),
    UNAUTHORIZED("unauthorized"),
}

enum class ErrorCategory(val tag: String) {
    RECIPIENT_MISSING("recipient_missing"),
    DELIVERY_FAILED("delivery_failed"),
    PUBLICATION_FAILED("publication_failed"),
    LEASE_EXPIRED("lease_expired"),
    VALIDATION_FAILED("validation_failed"),
    CONFLICT("conflict"),
    UNAUTHORIZED("unauthorized"),
    UNKNOWN("unknown"),
}

enum class Integration(val tag: String) {
    EMAIL("email"),
    QUOTATION_DECISIONS("quotation_decisions"),
    EVENT_BUS("event_bus"),
}
