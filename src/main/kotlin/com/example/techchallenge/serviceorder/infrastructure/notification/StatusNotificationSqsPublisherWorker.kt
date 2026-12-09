package com.example.techchallenge.serviceorder.infrastructure.notification

import com.example.techchallenge.serviceorder.application.port.ErrorCategory
import com.example.techchallenge.serviceorder.application.port.Integration
import com.example.techchallenge.serviceorder.application.port.ServiceOrderTelemetry
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionTemplate
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.sqs.SqsClient
import software.amazon.awssdk.services.sqs.model.SendMessageRequest
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

@Configuration
class StatusNotificationSqsConfiguration {
    @Bean
    @ConditionalOnExpression("'\${garage-flow.notifications.enabled:false}' == 'true' && '\${garage-flow.notifications.transport:smtp}' == 'sqs'")
    fun statusNotificationSqsClient(
        @Value("\${garage-flow.notifications.sqs.region}") region: String,
    ): SqsClient = SqsClient.builder().region(Region.of(region)).build()
}

data class PendingQueuePublication(
    val id: UUID,
    val leaseId: UUID,
    val orderId: UUID,
    val status: String,
    val recipient: String,
    val occurredAt: Instant,
)

@Component
@ConditionalOnExpression("'\${garage-flow.notifications.enabled:false}' == 'true' && '\${garage-flow.notifications.transport:smtp}' == 'sqs'")
class StatusNotificationSqsPublisherWorker(
    private val jdbc: JdbcTemplate,
    private val transactions: TransactionTemplate,
    private val sqs: SqsClient,
    private val telemetry: ServiceOrderTelemetry,
    @param:Value("\${garage-flow.notifications.sqs.queue-url}") private val queueUrl: String,
) {
    init {
        require(queueUrl.isNotBlank()) { "garage-flow.notifications.sqs.queue-url must be configured when SQS transport is enabled" }
    }

    @Scheduled(fixedDelayString = "\${garage-flow.notifications.poll-delay-ms:5000}")
    fun publishNext() {
        val leaseId = UUID.randomUUID()
        val notification = transactions.execute {
            val leaseExpired = jdbc.update("""UPDATE status_notifications SET state = 'FAILED', lease_id = NULL, lease_until = NULL,
                last_error = 'Publication lease expired after maximum attempts'
                WHERE state = 'PUBLISHING' AND lease_until < now() AND attempts >= 5""")
            if (leaseExpired > 0) {
                telemetry.notificationFailed(ErrorCategory.LEASE_EXPIRED, leaseExpired.toLong())
            }
            jdbc.query(
                """UPDATE status_notifications SET state = 'PUBLISHING', lease_id = ?,
                    lease_until = now() + interval '2 minutes', attempts = attempts + 1
                    WHERE id = (SELECT id FROM status_notifications
                        WHERE (state = 'PENDING' AND next_attempt_at <= now())
                           OR (state = 'PUBLISHING' AND lease_until < now())
                        ORDER BY created_at, id FOR UPDATE SKIP LOCKED LIMIT 1)
                    RETURNING id, service_order_id, status, recipient, created_at""",
                { row, _ ->
                    PendingQueuePublication(
                        row.getObject("id", UUID::class.java), leaseId,
                        row.getObject("service_order_id", UUID::class.java), row.getString("status"),
                        row.getString("recipient"), row.getObject("created_at", Timestamp::class.java).toInstant(),
                    )
                },
                leaseId,
            ).firstOrNull()
        } ?: return

        try {
            val response = sqs.sendMessage(
                SendMessageRequest.builder()
                    .queueUrl(queueUrl)
                    .messageBody(notificationPayload(notification))
                    .messageGroupId(notification.orderId.toString())
                    .messageDeduplicationId(notification.id.toString())
                    .build(),
            )
            val marked = jdbc.update("""UPDATE status_notifications SET state = 'PUBLISHED', published_at = now(),
                queue_message_id = ?, lease_id = NULL, lease_until = NULL
                WHERE id = ? AND lease_id = ?""", response.messageId(), notification.id, notification.leaseId)
            if (marked > 0) {
                telemetry.notificationSent()
            }
        } catch (exception: Exception) {
            jdbc.update("""UPDATE status_notifications SET state = CASE WHEN attempts >= 5 THEN 'FAILED' ELSE 'PENDING' END,
                next_attempt_at = now() + interval '1 minute', lease_id = NULL, lease_until = NULL, last_error = ?
                WHERE id = ? AND lease_id = ?""", exception.javaClass.simpleName.take(120), notification.id, notification.leaseId)
            telemetry.notificationFailed(ErrorCategory.PUBLICATION_FAILED)
            telemetry.integrationError(Integration.EVENT_BUS, ErrorCategory.PUBLICATION_FAILED)
            logger.atWarn()
                .addKeyValue("notificationId", notification.id.toString())
                .addKeyValue("error_type", ErrorCategory.PUBLICATION_FAILED.tag)
                .addKeyValue("exceptionType", exception.javaClass.simpleName)
                .log("Status notification queue publication failed")
        }
    }

    private fun notificationPayload(notification: PendingQueuePublication): String {
        val fields = linkedMapOf(
            "version" to "1",
            "eventId" to notification.id.toString(),
            "orderId" to notification.orderId.toString(),
            "status" to notification.status,
            "occurredAt" to notification.occurredAt.toString(),
            "recipient" to notification.recipient,
        )
        return fields.entries.joinToString(prefix = "{", postfix = "}") { (key, value) ->
            "\"$key\":${if (key == "version") value else "\"${jsonEscape(value)}\""}"
        }
    }

    private fun jsonEscape(value: String): String = buildString(value.length) {
        value.forEach { char ->
            when (char) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (char.code < 0x20) append("\\u%04x".format(char.code)) else append(char)
            }
        }
    }

    companion object {
        private val logger = LoggerFactory.getLogger(StatusNotificationSqsPublisherWorker::class.java)
    }
}
