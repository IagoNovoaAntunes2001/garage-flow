package com.example.techchallenge.serviceorder.infrastructure.notification

import com.example.techchallenge.serviceorder.application.port.ServiceOrderRepository
import com.example.techchallenge.serviceorder.domain.model.CustomerSnapshot
import com.example.techchallenge.serviceorder.domain.model.ItemSourceType
import com.example.techchallenge.serviceorder.domain.model.ServiceOrder
import com.example.techchallenge.serviceorder.domain.model.ServiceOrderItem
import com.example.techchallenge.serviceorder.domain.model.VehicleSnapshot
import com.example.techchallenge.shared.domain.CustomerId
import com.example.techchallenge.shared.domain.DocumentType
import com.example.techchallenge.shared.domain.Money
import com.example.techchallenge.shared.domain.ServiceOrderId
import com.example.techchallenge.shared.domain.VehicleId
import com.example.techchallenge.support.PostgreSqlIntegrationTest
import io.micrometer.core.instrument.MeterRegistry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import java.time.Instant
import java.util.UUID

class RecipientMissingTelemetryIntegrationTest : PostgreSqlIntegrationTest() {
    @Autowired private lateinit var serviceOrders: ServiceOrderRepository
    @Autowired private lateinit var jdbcTemplate: JdbcTemplate
    @Autowired private lateinit var meterRegistry: MeterRegistry

    @Test
    fun `records recipient missing when a status notification cannot be addressed`() {
        val customerUuid = UUID.randomUUID()
        val vehicleUuid = UUID.randomUUID()
        val now = Instant.now()
        jdbcTemplate.update(
            """INSERT INTO customers (id, document_type, document_value, name, active, created_at, updated_at, version)
               VALUES (?, 'CPF', '52998224725', 'Maria Silva', true, ?, ?, 0)""",
            customerUuid, java.sql.Timestamp.from(now), java.sql.Timestamp.from(now),
        )
        jdbcTemplate.update(
            """INSERT INTO vehicles (id, customer_id, license_plate, brand, model, production_year, active, created_at, updated_at, version)
               VALUES (?, ?, 'ABC1D23', 'Ford', 'Ka', 2020, true, ?, ?, 0)""",
            vehicleUuid, customerUuid, java.sql.Timestamp.from(now), java.sql.Timestamp.from(now),
        )
        val before = recipientMissingCount()

        serviceOrders.save(
            ServiceOrder.create(
                ServiceOrderId.new(),
                CustomerSnapshot(CustomerId(customerUuid), DocumentType.CPF, "***.982.247-**", "Maria Silva"),
                VehicleSnapshot(VehicleId(vehicleUuid), "ABC1D23", "Ford", "Ka", 2020),
                listOf(
                    ServiceOrderItem(
                        UUID.randomUUID(),
                        ItemSourceType.SERVICE,
                        UUID.randomUUID(),
                        "Oil Change",
                        1,
                        Money.of("120.00"),
                    ),
                ),
                "b".repeat(64),
                now.plusSeconds(3600),
                now,
            ),
        )

        assertEquals(before + 1.0, recipientMissingCount(), 0.0001)
        val state = jdbcTemplate.queryForObject(
            "SELECT state FROM status_notifications WHERE service_order_id = ?",
            String::class.java,
            serviceOrderId(),
        )
        assertEquals("FAILED", state)
    }

    private fun recipientMissingCount(): Double =
        meterRegistry.find("garage.flow.status.notifications.failed")
            .tags("error_type", "recipient_missing")
            .counter()
            ?.count() ?: 0.0

    private fun serviceOrderId(): UUID = jdbcTemplate.queryForObject("SELECT id FROM service_orders", UUID::class.java)!!
}
