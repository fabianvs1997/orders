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
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static com.pase.orders.logging.LogSanitizer.clean;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "createdAt");

    private final OrderRepository orderRepository;

    @Override
    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        String origin = request.origin().trim();
        String destination = request.destination().trim();
        log.info("Creating order origin={} destination={}", clean(origin), clean(destination));

        Order saved = orderRepository.save(Order.create(origin, destination));

        log.info("Order created orderId={} status={}", saved.getId(), saved.getStatus());
        return OrderResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public OrderResponse changeStatus(UUID id, OrderStatus status) {
        log.info("Changing order status orderId={} targetStatus={}", id, status);

        Order order = getOrThrow(id);
        OrderStatus previous = order.getStatus();
        order.changeStatus(status);
        Order saved = orderRepository.saveAndFlush(order);

        log.info("Order status changed orderId={} from={} to={}", id, previous, saved.getStatus());
        return OrderResponse.fromEntity(saved);
    }

    @Override
    public OrderResponse findById(UUID id) {
        log.info("Fetching order orderId={}", id);
        Order order = getOrThrow(id);
        log.debug("Order fetched orderId={} status={}", id, order.getStatus());
        return OrderResponse.fromEntity(order);
    }

    @Override
    public List<OrderResponse> findAll(OrderFilterRequest filter) {
        log.info("Listing orders status={} fromDate={} toDate={} origin={} destination={}",
                filter.status(), filter.fromDate(), filter.toDate(),
                clean(filter.origin()), clean(filter.destination()));

        List<OrderResponse> result = orderRepository.findAll(OrderSpecifications.fromFilter(filter), DEFAULT_SORT)
                .stream()
                .map(OrderResponse::fromEntity)
                .toList();

        log.info("Orders listed count={}", result.size());
        return result;
    }

    private Order getOrThrow(UUID id) {
        return orderRepository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }
}
