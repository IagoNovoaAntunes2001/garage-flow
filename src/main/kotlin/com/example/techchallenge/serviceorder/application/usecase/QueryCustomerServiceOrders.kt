package com.example.techchallenge.serviceorder.application.usecase

import com.example.techchallenge.serviceorder.application.port.ServiceOrderRepository
import com.example.techchallenge.serviceorder.domain.model.ServiceOrderStatus
import com.example.techchallenge.shared.api.PageRequestDto
import com.example.techchallenge.shared.domain.CustomerId
import com.example.techchallenge.shared.domain.ResourceNotFoundException
import com.example.techchallenge.shared.domain.ServiceOrderId
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class QueryCustomerServiceOrders(private val orders: ServiceOrderRepository) {
    @Transactional(readOnly = true)
    fun get(id: ServiceOrderId, customerId: CustomerId) =
        orders.findOwnedById(id, customerId) ?: throw ResourceNotFoundException("ServiceOrder not found")

    @Transactional(readOnly = true)
    fun list(customerId: CustomerId, status: ServiceOrderStatus?, page: PageRequestDto) =
        orders.listOwned(customerId, status, page.page, page.size)
}
