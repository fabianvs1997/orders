package com.pase.orders.service;

import com.pase.orders.entity.OrderStatus;
import com.pase.orders.request.CreateOrderRequest;
import com.pase.orders.request.OrderFilterRequest;
import com.pase.orders.response.OrderResponse;

import java.util.List;
import java.util.UUID;

public interface OrderService {

    OrderResponse create(CreateOrderRequest request);

    OrderResponse changeStatus(UUID id, OrderStatus status);

    OrderResponse findById(UUID id);

    List<OrderResponse> findAll(OrderFilterRequest filter);
}
