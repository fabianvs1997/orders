package com.pase.orders.service.impl;

import com.pase.orders.entity.Order;
import com.pase.orders.entity.OrderStatus;
import com.pase.orders.exception.OrderNotFoundException;
import com.pase.orders.repository.OrderRepository;
import com.pase.orders.repository.OrderSpecifications;
import com.pase.orders.request.CreateOrderRequest;
import com.pase.orders.request.OrderFilterRequest;
import com.pase.orders.response.OrderResponse;
import com.pase.orders.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "createdAt");

    private final OrderRepository orderRepository;

    @Override
    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        Order order = Order.create(request.origin().trim(), request.destination().trim());
        return OrderResponse.fromEntity(orderRepository.save(order));
    }

    @Override
    @Transactional
    public OrderResponse changeStatus(UUID id, OrderStatus status) {
        Order order = getOrThrow(id);
        order.changeStatus(status);
        return OrderResponse.fromEntity(orderRepository.saveAndFlush(order));
    }

    @Override
    public OrderResponse findById(UUID id) {
        return OrderResponse.fromEntity(getOrThrow(id));
    }

    @Override
    public List<OrderResponse> findAll(OrderFilterRequest filter) {
        return orderRepository.findAll(OrderSpecifications.fromFilter(filter), DEFAULT_SORT)
                .stream()
                .map(OrderResponse::fromEntity)
                .toList();
    }

    private Order getOrThrow(UUID id) {
        return orderRepository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }
}
