package com.pase.orders.service;

import com.pase.orders.entity.OrderStatus;
import com.pase.orders.request.CreateOrderRequest;
import com.pase.orders.response.OrderResponse;
import com.pase.orders.request.UpdateOrderRequest;

import java.util.List;
import java.util.UUID;

/**
 * DIP: el controlador depende de esta abstraccion, no de la implementacion.
 * ISP: expone solo las operaciones que necesita el cliente (CRUD + cambio de estado).
 */
public interface OrderService {

    OrderResponse create(CreateOrderRequest request);

    OrderResponse findById(UUID id);

    List<OrderResponse> findAll(OrderStatus status);

    OrderResponse update(UUID id, UpdateOrderRequest request);

    OrderResponse updateStatus(UUID id, OrderStatus status);

    void delete(UUID id);
}
