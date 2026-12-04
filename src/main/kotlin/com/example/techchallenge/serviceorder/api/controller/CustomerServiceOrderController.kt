package com.example.techchallenge.serviceorder.api.controller

import com.example.techchallenge.serviceorder.api.ServiceOrderDetailResponse
import com.example.techchallenge.serviceorder.api.toDetailResponse
import com.example.techchallenge.serviceorder.application.usecase.QueryCustomerServiceOrders
import com.example.techchallenge.serviceorder.domain.model.ServiceOrderStatus
import com.example.techchallenge.shared.api.PageRequestDto
import com.example.techchallenge.shared.api.PageResponse
import com.example.techchallenge.shared.domain.CustomerId
import com.example.techchallenge.shared.domain.ServiceOrderId
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/customer/service-orders")
@SecurityRequirement(name = "bearerAuth")
class CustomerServiceOrderController(
    private val query: QueryCustomerServiceOrders,
) {
    @GetMapping("/{serviceOrderId}")
    fun detail(@PathVariable serviceOrderId: UUID, authentication: Authentication): ServiceOrderDetailResponse =
        query.get(ServiceOrderId(serviceOrderId), customerId(authentication)).toDetailResponse()

    @GetMapping
    fun list(
        authentication: Authentication,
        @RequestParam(required = false) status: ServiceOrderStatus?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): PageResponse<ServiceOrderDetailResponse> {
        val result = query.list(customerId(authentication), status, PageRequestDto.of(page, size))
        return PageResponse(result.content.map { it.toDetailResponse() }, result.page, result.size, result.totalElements, result.totalPages)
    }

    private fun customerId(authentication: Authentication): CustomerId =
        CustomerId(UUID.fromString((authentication.principal as Jwt).subject))
}
