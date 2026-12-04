package com.example.techchallenge.serviceorder.api

import com.example.techchallenge.support.PostgreSqlIntegrationTest
import com.nimbusds.jose.jwk.source.ImmutableSecret
import org.hamcrest.Matchers.hasSize
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.test.context.TestPropertySource
import org.springframework.test.web.servlet.MockHttpServletRequestDsl
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.nio.charset.StandardCharsets
import java.time.Instant
import javax.crypto.spec.SecretKeySpec

@AutoConfigureMockMvc
@TestPropertySource(
    properties = [
        "garage-flow.security.bootstrap.enabled=true",
        "garage-flow.security.bootstrap.username=customer-order-admin",
        "garage-flow.security.bootstrap.password=SecurePassword123!",
    ],
)
class CustomerServiceOrderAuthorizationIntegrationTest : PostgreSqlIntegrationTest() {
    @Autowired private lateinit var mockMvc: MockMvc

    @Test
    fun `customer accesses only service orders owned by the token subject`() {
        val adminToken = issueAdminToken()
        val customerId = createCustomer(adminToken)
        val otherCustomerId = createCustomer(adminToken, document = "11144477735")
        val serviceId = createCatalogService(adminToken)
        val partId = createInventoryItem(adminToken)
        val orderId = createServiceOrder(adminToken, createVehicle(adminToken, customerId), serviceId, partId)
        val otherOrderId = createServiceOrder(
            adminToken,
            createVehicle(adminToken, otherCustomerId, plate = "DEF2G34"),
            serviceId,
            partId,
            customerDocument = "11144477735",
        )
        val customerToken = customerToken(customerId)

        mockMvc.get("/api/v1/customer/service-orders") {
            bearer(customerToken)
        }.andExpect {
            status { isOk() }
            jsonPath("$.content", hasSize<Any>(1))
            jsonPath("$.content[0].id") { value(orderId) }
        }
        mockMvc.get("/api/v1/customer/service-orders/$orderId") {
            bearer(customerToken)
        }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value(orderId) }
            jsonPath("$.customer.id") { value(customerId) }
        }
        mockMvc.get("/api/v1/customer/service-orders/$otherOrderId") {
            bearer(customerToken)
        }.andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("RESOURCE_NOT_FOUND") }
        }
        mockMvc.get("/api/v1/admin/service-orders") {
            bearer(adminToken)
        }.andExpect {
            status { isOk() }
            jsonPath("$.content", hasSize<Any>(2))
        }
    }

    @Test
    fun `customer route rejects missing administrative malformed and expired tokens`() {
        val adminToken = issueAdminToken()
        val customerId = createCustomer(adminToken)

        mockMvc.get("/api/v1/customer/service-orders").andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("UNAUTHORIZED") }
        }
        mockMvc.get("/api/v1/customer/service-orders") {
            bearer(adminToken)
        }.andExpect {
            status { isForbidden() }
            jsonPath("$.code") { value("FORBIDDEN") }
        }
        mockMvc.get("/api/v1/customer/service-orders") {
            bearer("invalid.jwt.value")
        }.andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("UNAUTHORIZED") }
        }
        mockMvc.get("/api/v1/customer/service-orders") {
            bearer(customerToken(customerId, issuedAt = Instant.now().minusSeconds(600), expiresAt = Instant.now().minusSeconds(60)))
        }.andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("UNAUTHORIZED") }
        }
    }

    @Test
    fun `customer token requires customer secret issuer audience role and UUID subject`() {
        val adminToken = issueAdminToken()
        val customerId = createCustomer(adminToken)

        listOf(
            customerToken(customerId, secret = ADMIN_SECRET),
            customerToken(customerId, secret = "wrong-customer-secret-0123456789012"),
            customerToken(customerId, issuer = "garage-flow-test"),
            customerToken(customerId, audience = "unexpected-audience"),
            customerToken("not-a-uuid"),
        ).forEach { token ->
            mockMvc.get("/api/v1/customer/service-orders") {
                bearer(token)
            }.andExpect {
                status { isUnauthorized() }
                jsonPath("$.code") { value("UNAUTHORIZED") }
            }
        }

        mockMvc.get("/api/v1/customer/service-orders") {
            bearer(customerToken(customerId))
        }.andExpect {
            status { isOk() }
        }
    }

    private fun createCustomer(adminToken: String, document: String = "52998224725"): String {
        val body = mockMvc.post("/api/v1/admin/customers") {
            bearer(adminToken); json()
            content = """{"document":"$document","name":"Maria Silva","email":null}"""
        }.andExpect { status { isCreated() } }.andReturn().response.contentAsString
        return extract(body, "id")
    }

    private fun createVehicle(adminToken: String, customerId: String, plate: String = "ABC1D23"): String {
        val body = mockMvc.post("/api/v1/admin/customers/$customerId/vehicles") {
            bearer(adminToken); json()
            content = """{"licensePlate":"$plate","brand":"Ford","model":"Ka","year":2020}"""
        }.andExpect { status { isCreated() } }.andReturn().response.contentAsString
        return extract(body, "id")
    }

    private fun createCatalogService(adminToken: String): String {
        val body = mockMvc.post("/api/v1/admin/services") {
            bearer(adminToken); json()
            content = """{"name":"Oil Change","description":"Oil Change description","price":120.00}"""
        }.andExpect { status { isCreated() } }.andReturn().response.contentAsString
        return extract(body, "id")
    }

    private fun createInventoryItem(adminToken: String): String {
        val body = mockMvc.post("/api/v1/admin/inventory-items") {
            bearer(adminToken); json()
            content = """{"type":"PART","name":"Oil filter","description":"Oil filter description","unitPrice":35.00,"availableQuantity":5}"""
        }.andExpect { status { isCreated() } }.andReturn().response.contentAsString
        return extract(body, "id")
    }

    private fun createServiceOrder(
        adminToken: String,
        vehicleId: String,
        serviceId: String,
        partId: String,
        customerDocument: String = "52998224725",
    ): String {
        val body = mockMvc.post("/api/v1/admin/service-orders") {
            bearer(adminToken); json()
            content = """{"customerDocument":"$customerDocument","vehicleId":"$vehicleId","items":[{"type":"SERVICE","referenceId":"$serviceId","quantity":1},{"type":"PART","referenceId":"$partId","quantity":1}]}"""
        }.andExpect { status { isCreated() } }.andReturn().response.contentAsString
        return extract(body, "id")
    }

    private fun issueAdminToken(): String {
        val body = mockMvc.post("/api/v1/auth/token") {
            json(); content = """{"username":"customer-order-admin","password":"SecurePassword123!"}"""
        }.andReturn().response.contentAsString
        return extract(body, "accessToken")
    }

    private fun customerToken(
        subject: String,
        secret: String = CUSTOMER_SECRET,
        issuer: String = CUSTOMER_ISSUER,
        audience: String = CUSTOMER_AUDIENCE,
        issuedAt: Instant = Instant.now(),
        expiresAt: Instant = Instant.now().plusSeconds(300),
    ): String {
        val key = SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256")
        val encoder = NimbusJwtEncoder(ImmutableSecret(key))
        val claims = JwtClaimsSet.builder()
            .issuer(issuer)
            .audience(listOf(audience))
            .subject(subject)
            .issuedAt(issuedAt)
            .expiresAt(expiresAt)
            .claim("roles", listOf("CUSTOMER"))
            .build()
        val header = JwsHeader.with(MacAlgorithm.HS256).build()
        return encoder.encode(JwtEncoderParameters.from(header, claims)).tokenValue
    }

    private fun extract(body: String, field: String): String = Regex(""""$field":"([^"]+)"""").find(body)!!.groupValues[1]
    private fun MockHttpServletRequestDsl.bearer(token: String) = header("Authorization", "Bearer $token")
    private fun MockHttpServletRequestDsl.json() { contentType = MediaType.APPLICATION_JSON }

    private companion object {
        const val ADMIN_SECRET = "01234567890123456789012345678901"
        const val CUSTOMER_SECRET = "customer-test-secret-012345678901234"
        const val CUSTOMER_ISSUER = "garage-flow-customer-test"
        const val CUSTOMER_AUDIENCE = "garage-flow-api-test"
    }
}
