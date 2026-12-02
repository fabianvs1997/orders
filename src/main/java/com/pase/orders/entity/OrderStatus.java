package com.pase.orders.entity;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Estados posibles de una orden y sus transiciones permitidas.
 * OCP: agregar un nuevo estado o regla solo requiere modificar este enum,
 * sin tocar el servicio ni el controlador.
 */
public enum OrderStatus {
    CREATED,
    IN_TRANSIT,
    DELIVERED,
    CANCELLED;

    public Set<OrderStatus> allowedTransitions() {
        return switch (this) {
            case CREATED -> EnumSet.of(IN_TRANSIT, CANCELLED);
            case IN_TRANSIT -> EnumSet.of(DELIVERED, CANCELLED);
            case DELIVERED, CANCELLED -> Collections.emptySet();
        };
    }

    public boolean canTransitionTo(OrderStatus target) {
        return allowedTransitions().contains(target);
    }
}
