package com.pase.orders.response;

import com.pase.orders.entity.Order;
import com.pase.orders.entity.OrderStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        OrderStatus status,
        String origin,
        String destination,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {

    public static OrderResponse fromEntity(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getStatus(),
                order.getOrigin(),
                order.getDestination(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
