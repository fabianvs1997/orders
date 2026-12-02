package com.pase.orders.service;

import com.pase.orders.entity.Order;
import com.pase.orders.entity.OrderStatus;
import com.pase.orders.exception.InvalidOrderStateException;
import com.pase.orders.exception.OrderNotFoundException;
import com.pase.orders.repository.OrderRepository;
import com.pase.orders.request.CreateOrderRequest;
import com.pase.orders.request.OrderFilterRequest;
import com.pase.orders.response.OrderResponse;
import com.pase.orders.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderServiceImpl(orderRepository);
    }

    @Test
    void createSetsStatusCreated() {
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.create(new CreateOrderRequest(" Lima ", "Cusco"));

        assertThat(response.status()).isEqualTo(OrderStatus.CREATED);
        assertThat(response.origin()).isEqualTo("Lima");
        assertThat(response.destination()).isEqualTo("Cusco");
    }

    @Test
    void findByIdThrowsWhenMissing() {
        UUID id = UUID.randomUUID();
        when(orderRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.findById(id)).isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void changeStatusFollowsAllowedTransition() {
        UUID id = UUID.randomUUID();
        Order order = Order.create("Lima", "Cusco");
        when(orderRepository.findById(id)).thenReturn(Optional.of(order));
        when(orderRepository.saveAndFlush(order)).thenReturn(order);

        OrderResponse response = orderService.changeStatus(id, OrderStatus.IN_TRANSIT);

        assertThat(response.status()).isEqualTo(OrderStatus.IN_TRANSIT);
    }

    @Test
    void changeStatusRejectsInvalidTransition() {
        UUID id = UUID.randomUUID();
        Order order = Order.create("Lima", "Cusco");
        when(orderRepository.findById(id)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.changeStatus(id, OrderStatus.DELIVERED))
                .isInstanceOf(InvalidOrderStateException.class);
    }

    @Test
    void changeStatusRejectsTransitionFromFinalState() {
        UUID id = UUID.randomUUID();
        Order order = Order.create("Lima", "Cusco");
        order.changeStatus(OrderStatus.CANCELLED);
        when(orderRepository.findById(id)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.changeStatus(id, OrderStatus.IN_TRANSIT))
                .isInstanceOf(InvalidOrderStateException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void findAllMapsResults() {
        when(orderRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(Order.create("Lima", "Cusco")));

        List<OrderResponse> result = orderService.findAll(
                new OrderFilterRequest(OrderStatus.CREATED, null, null, "lim", null));

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().origin()).isEqualTo("Lima");
    }
}
