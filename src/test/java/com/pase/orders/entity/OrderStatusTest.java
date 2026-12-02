package com.pase.orders.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static com.pase.orders.entity.OrderStatus.CANCELLED;
import static com.pase.orders.entity.OrderStatus.CREATED;
import static com.pase.orders.entity.OrderStatus.DELIVERED;
import static com.pase.orders.entity.OrderStatus.IN_TRANSIT;
import static org.assertj.core.api.Assertions.assertThat;

class OrderStatusTest {

    @Test
    @DisplayName("CREATED solo puede pasar a IN_TRANSIT o CANCELLED")
    void createdTransitions() {
        assertThat(CREATED.allowedTransitions()).containsExactlyInAnyOrder(IN_TRANSIT, CANCELLED);
    }

    @Test
    @DisplayName("IN_TRANSIT solo puede pasar a DELIVERED o CANCELLED")
    void inTransitTransitions() {
        assertThat(IN_TRANSIT.allowedTransitions()).containsExactlyInAnyOrder(DELIVERED, CANCELLED);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"DELIVERED", "CANCELLED"})
    @DisplayName("Los estados finales no admiten transiciones")
    void finalStatesHaveNoTransitions(OrderStatus status) {
        assertThat(status.allowedTransitions()).isEmpty();
    }

    @ParameterizedTest(name = "{0} -> {1} = {2}")
    @CsvSource({
            "CREATED,    CREATED,    false",
            "CREATED,    IN_TRANSIT, true",
            "CREATED,    DELIVERED,  false",
            "CREATED,    CANCELLED,  true",
            "IN_TRANSIT, CREATED,    false",
            "IN_TRANSIT, IN_TRANSIT, false",
            "IN_TRANSIT, DELIVERED,  true",
            "IN_TRANSIT, CANCELLED,  true",
            "DELIVERED,  CREATED,    false",
            "DELIVERED,  IN_TRANSIT, false",
            "DELIVERED,  DELIVERED,  false",
            "DELIVERED,  CANCELLED,  false",
            "CANCELLED,  CREATED,    false",
            "CANCELLED,  IN_TRANSIT, false",
            "CANCELLED,  DELIVERED,  false",
            "CANCELLED,  CANCELLED,  false"
    })
    @DisplayName("Matriz completa de transiciones")
    void canTransitionTo(OrderStatus from, OrderStatus to, boolean expected) {
        assertThat(from.canTransitionTo(to)).isEqualTo(expected);
    }
}
