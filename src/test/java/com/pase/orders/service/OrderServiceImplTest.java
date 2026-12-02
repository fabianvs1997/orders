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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @Captor
    private ArgumentCaptor<Order> orderCaptor;

    private OrderService orderService;

    private final UUID id = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        orderService = new OrderServiceImpl(orderRepository);
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("Guarda la orden en estado CREATED con origen y destino recortados")
        void createsTrimmedOrder() {
            when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

            OrderResponse response = orderService.create(new CreateOrderRequest(" Lima ", "\tCusco  "));

            verify(orderRepository).save(orderCaptor.capture());
            Order saved = orderCaptor.getValue();
            assertThat(saved.getStatus()).isEqualTo(OrderStatus.CREATED);
            assertThat(saved.getOrigin()).isEqualTo("Lima");
            assertThat(saved.getDestination()).isEqualTo("Cusco");

            assertThat(response.status()).isEqualTo(OrderStatus.CREATED);
            assertThat(response.origin()).isEqualTo("Lima");
            assertThat(response.destination()).isEqualTo("Cusco");
        }
    }

    @Nested
    @DisplayName("findById")
    class FindById {

        @Test
        @DisplayName("Devuelve la orden cuando existe")
        void returnsOrder() {
            when(orderRepository.findById(id)).thenReturn(Optional.of(Order.create("Lima", "Cusco")));

            OrderResponse response = orderService.findById(id);

            assertThat(response.origin()).isEqualTo("Lima");
            assertThat(response.destination()).isEqualTo("Cusco");
            assertThat(response.status()).isEqualTo(OrderStatus.CREATED);
        }

        @Test
        @DisplayName("Lanza OrderNotFoundException cuando no existe")
        void throwsWhenMissing() {
            when(orderRepository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderService.findById(id))
                    .isInstanceOf(OrderNotFoundException.class)
                    .hasMessage("Order not found: " + id);
        }
    }

    @Nested
    @DisplayName("changeStatus")
    class ChangeStatus {

        @Test
        @DisplayName("Aplica una transicion permitida y persiste con saveAndFlush")
        void appliesAllowedTransition() {
            Order order = Order.create("Lima", "Cusco");
            when(orderRepository.findById(id)).thenReturn(Optional.of(order));
            when(orderRepository.saveAndFlush(order)).thenReturn(order);

            OrderResponse response = orderService.changeStatus(id, OrderStatus.IN_TRANSIT);

            assertThat(response.status()).isEqualTo(OrderStatus.IN_TRANSIT);
            verify(orderRepository).saveAndFlush(order);
        }

        @Test
        @DisplayName("Rechaza una transicion no permitida sin persistir")
        void rejectsInvalidTransition() {
            Order order = Order.create("Lima", "Cusco");
            when(orderRepository.findById(id)).thenReturn(Optional.of(order));

            assertThatThrownBy(() -> orderService.changeStatus(id, OrderStatus.DELIVERED))
                    .isInstanceOf(InvalidOrderStateException.class)
                    .hasMessage("Cannot change status from CREATED to DELIVERED");
            verify(orderRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("Rechaza cambios desde un estado final")
        void rejectsTransitionFromFinalState() {
            Order order = Order.create("Lima", "Cusco");
            order.changeStatus(OrderStatus.CANCELLED);
            when(orderRepository.findById(id)).thenReturn(Optional.of(order));

            assertThatThrownBy(() -> orderService.changeStatus(id, OrderStatus.IN_TRANSIT))
                    .isInstanceOf(InvalidOrderStateException.class);
            verify(orderRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("Lanza OrderNotFoundException si la orden no existe")
        void throwsWhenMissing() {
            when(orderRepository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderService.changeStatus(id, OrderStatus.IN_TRANSIT))
                    .isInstanceOf(OrderNotFoundException.class);
            verify(orderRepository, never()).saveAndFlush(any());
        }
    }

    @Nested
    @DisplayName("findAll")
    @SuppressWarnings("unchecked")
    class FindAll {

        @Captor
        private ArgumentCaptor<Sort> sortCaptor;

        @Test
        @DisplayName("Mapea los resultados y ordena por createdAt descendente")
        void mapsResultsSortedByCreatedAtDesc() {
            when(orderRepository.findAll(any(Specification.class), any(Sort.class)))
                    .thenReturn(List.of(Order.create("Lima", "Cusco"), Order.create("Arequipa", "Puno")));

            List<OrderResponse> result = orderService.findAll(
                    new OrderFilterRequest(OrderStatus.CREATED, null, null, "a", null));

            assertThat(result).extracting(OrderResponse::origin).containsExactly("Lima", "Arequipa");
            verify(orderRepository).findAll(any(Specification.class), sortCaptor.capture());
            Sort.Order sortOrder = sortCaptor.getValue().getOrderFor("createdAt");
            assertThat(sortOrder).isNotNull();
            assertThat(sortOrder.getDirection()).isEqualTo(Sort.Direction.DESC);
        }

        @Test
        @DisplayName("Devuelve lista vacia cuando no hay coincidencias")
        void returnsEmptyList() {
            when(orderRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of());

            assertThat(orderService.findAll(new OrderFilterRequest(null, null, null, null, null))).isEmpty();
        }
    }
}
