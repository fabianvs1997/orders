package com.pase.orders.entity;

import com.pase.orders.exception.InvalidOrderStateException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderTest {

    @Test
    @DisplayName("create inicializa la orden en estado CREATED sin id ni fechas")
    void createInitializesOrder() {
        Order order = Order.create("Lima", "Cusco");

        assertThat(order.getId()).isNull();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(order.getOrigin()).isEqualTo("Lima");
        assertThat(order.getDestination()).isEqualTo("Cusco");
        assertThat(order.getCreatedAt()).isNull();
        assertThat(order.getUpdatedAt()).isNull();
    }

    @Test
    @DisplayName("changeStatus aplica una transicion permitida")
    void changeStatusAllowed() {
        Order order = Order.create("Lima", "Cusco");

        order.changeStatus(OrderStatus.IN_TRANSIT);
        order.changeStatus(OrderStatus.DELIVERED);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.DELIVERED);
    }

    @Test
    @DisplayName("changeStatus rechaza una transicion no permitida y no modifica el estado")
    void changeStatusRejected() {
        Order order = Order.create("Lima", "Cusco");

        assertThatThrownBy(() -> order.changeStatus(OrderStatus.DELIVERED))
                .isInstanceOf(InvalidOrderStateException.class)
                .hasMessage("Cannot change status from CREATED to DELIVERED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    @Test
    @DisplayName("onCreate asigna createdAt y updatedAt iguales en UTC")
    void onCreateSetsTimestamps() {
        Order order = Order.create("Lima", "Cusco");

        order.onCreate();

        assertThat(order.getCreatedAt()).isNotNull();
        assertThat(order.getCreatedAt().getOffset()).isEqualTo(ZoneOffset.UTC);
        assertThat(order.getUpdatedAt()).isEqualTo(order.getCreatedAt());
    }

    @Test
    @DisplayName("onUpdate refresca updatedAt sin tocar createdAt")
    void onUpdateRefreshesUpdatedAt() throws InterruptedException {
        Order order = Order.create("Lima", "Cusco");
        order.onCreate();
        var createdAt = order.getCreatedAt();
        Thread.sleep(5);

        order.onUpdate();

        assertThat(order.getCreatedAt()).isEqualTo(createdAt);
        assertThat(order.getUpdatedAt()).isAfter(createdAt);
        assertThat(order.getUpdatedAt().getOffset()).isEqualTo(ZoneOffset.UTC);
    }
}
