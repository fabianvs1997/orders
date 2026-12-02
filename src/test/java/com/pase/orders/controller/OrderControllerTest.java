package com.pase.orders.controller;

import com.pase.orders.entity.OrderStatus;
import com.pase.orders.exception.InvalidOrderStateException;
import com.pase.orders.exception.OrderNotFoundException;
import com.pase.orders.request.CreateOrderRequest;
import com.pase.orders.request.OrderFilterRequest;
import com.pase.orders.response.OrderResponse;
import com.pase.orders.service.OrderService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de la capa web: mapeo HTTP, validaciones y traduccion de errores
 * del {@link com.pase.orders.exception.GlobalExceptionHandler}.
 */
@WebMvcTest(OrderController.class)
class OrderControllerTest {

    private static final String BASE = "/api/v1/orders";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private OrderService orderService;

    private final UUID id = UUID.fromString("c2d82cee-0dcf-4c49-9f7e-6c0af7e111e0");
    private final OffsetDateTime now = OffsetDateTime.of(2026, 12, 1, 10, 0, 0, 0, ZoneOffset.UTC);

    private OrderResponse response(OrderStatus status) {
        return new OrderResponse(id, status, "Lima", "Cusco", now, now);
    }

    @Nested
    @DisplayName("POST /api/v1/orders")
    class Create {

        @Test
        @DisplayName("201 con Location y cuerpo de la orden creada")
        void createsOrder() throws Exception {
            when(orderService.create(any())).thenReturn(response(OrderStatus.CREATED));

            mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"origin\":\"Lima\",\"destination\":\"Cusco\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", endsWith(BASE + "/" + id)))
                    .andExpect(jsonPath("$.id").value(id.toString()))
                    .andExpect(jsonPath("$.status").value("CREATED"))
                    .andExpect(jsonPath("$.origin").value("Lima"))
                    .andExpect(jsonPath("$.destination").value("Cusco"))
                    .andExpect(jsonPath("$.createdAt").exists())
                    .andExpect(jsonPath("$.updatedAt").exists());

            verify(orderService).create(new CreateOrderRequest("Lima", "Cusco"));
        }

        @Test
        @DisplayName("400 con errores por campo cuando faltan datos")
        void validationErrors() throws Exception {
            mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"origin\":\"\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.detail").value("Validation failed"))
                    .andExpect(jsonPath("$.errors.origin").exists())
                    .andExpect(jsonPath("$.errors.destination").exists());

            verifyNoInteractions(orderService);
        }

        @Test
        @DisplayName("400 cuando un campo supera 255 caracteres")
        void tooLong() throws Exception {
            mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"origin\":\"" + "x".repeat(256) + "\",\"destination\":\"Cusco\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.origin").exists());
        }

        @Test
        @DisplayName("400 con un unico mensaje por campo aunque falle mas de una regla")
        void multipleViolationsOnSameField() throws Exception {
            // 256 espacios: falla @NotBlank y @Size(max = 255) sobre el mismo campo
            mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"origin\":\"" + " ".repeat(256) + "\",\"destination\":\"Cusco\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.origin").isString());

            verifyNoInteractions(orderService);
        }

        @Test
        @DisplayName("400 cuando el JSON esta mal formado")
        void malformedJson() throws Exception {
            mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{\"origin\":"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Malformed request or invalid value"));

            verifyNoInteractions(orderService);
        }
    }

    @Nested
    @DisplayName("PATCH /api/v1/orders/{id}/status")
    class ChangeStatus {

        @Test
        @DisplayName("200 con la orden actualizada")
        void changesStatus() throws Exception {
            when(orderService.changeStatus(id, OrderStatus.IN_TRANSIT)).thenReturn(response(OrderStatus.IN_TRANSIT));

            mvc.perform(patch(BASE + "/{id}/status", id).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"IN_TRANSIT\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("IN_TRANSIT"));
        }

        @Test
        @DisplayName("409 cuando la transicion no es valida")
        void invalidTransition() throws Exception {
            when(orderService.changeStatus(id, OrderStatus.CREATED))
                    .thenThrow(new InvalidOrderStateException("Cannot change status from DELIVERED to CREATED"));

            mvc.perform(patch(BASE + "/{id}/status", id).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"CREATED\"}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.detail").value("Cannot change status from DELIVERED to CREATED"));
        }

        @Test
        @DisplayName("404 cuando la orden no existe")
        void notFound() throws Exception {
            when(orderService.changeStatus(id, OrderStatus.IN_TRANSIT)).thenThrow(new OrderNotFoundException(id));

            mvc.perform(patch(BASE + "/{id}/status", id).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"IN_TRANSIT\"}"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("Order not found: " + id));
        }

        @Test
        @DisplayName("400 cuando status es nulo")
        void nullStatus() throws Exception {
            mvc.perform(patch(BASE + "/{id}/status", id).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":null}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.status").exists());

            verifyNoInteractions(orderService);
        }

        @Test
        @DisplayName("400 cuando status no es un valor del enum")
        void unknownStatus() throws Exception {
            mvc.perform(patch(BASE + "/{id}/status", id).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"SHIPPED\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Malformed request or invalid value"));

            verifyNoInteractions(orderService);
        }
    }

    @Nested
    @DisplayName("GET /api/v1/orders/{id}")
    class FindById {

        @Test
        @DisplayName("200 con la orden")
        void found() throws Exception {
            when(orderService.findById(id)).thenReturn(response(OrderStatus.DELIVERED));

            mvc.perform(get(BASE + "/{id}", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(id.toString()))
                    .andExpect(jsonPath("$.status").value("DELIVERED"));
        }

        @Test
        @DisplayName("404 cuando no existe")
        void notFound() throws Exception {
            when(orderService.findById(id)).thenThrow(new OrderNotFoundException(id));

            mvc.perform(get(BASE + "/{id}", id))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @DisplayName("400 cuando el id no es un UUID")
        void invalidUuid() throws Exception {
            mvc.perform(get(BASE + "/no-es-uuid"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Malformed request or invalid value"));

            verifyNoInteractions(orderService);
        }
    }

    @Nested
    @DisplayName("GET /api/v1/orders")
    class FindAll {

        @Test
        @DisplayName("200 con todos los filtros enlazados al request")
        void bindsAllFilters() throws Exception {
            when(orderService.findAll(any())).thenReturn(List.of(response(OrderStatus.IN_TRANSIT)));

            mvc.perform(get(BASE)
                            .param("status", "IN_TRANSIT")
                            .param("fromDate", "2026-12-01")
                            .param("toDate", "2026-12-31")
                            .param("origin", "lima")
                            .param("destination", "cusco"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].status").value("IN_TRANSIT"));

            ArgumentCaptor<OrderFilterRequest> captor = ArgumentCaptor.forClass(OrderFilterRequest.class);
            verify(orderService).findAll(captor.capture());
            assertThat(captor.getValue()).isEqualTo(new OrderFilterRequest(
                    OrderStatus.IN_TRANSIT, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), "lima", "cusco"));
        }

        @Test
        @DisplayName("200 con lista vacia sin filtros")
        void noFilters() throws Exception {
            when(orderService.findAll(any())).thenReturn(List.of());

            mvc.perform(get(BASE))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        @DisplayName("400 cuando fromDate es posterior a toDate")
        void invalidRange() throws Exception {
            mvc.perform(get(BASE).param("fromDate", "2026-12-05").param("toDate", "2026-12-01"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Validation failed"))
                    .andExpect(jsonPath("$.errors.dateRangeValid").value("fromDate must be before or equal to toDate"));

            verifyNoInteractions(orderService);
        }

        @Test
        @DisplayName("400 cuando status o fecha tienen formato invalido")
        void invalidParams() throws Exception {
            mvc.perform(get(BASE).param("status", "SHIPPED").param("fromDate", "01-12-2026"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.status").exists())
                    .andExpect(jsonPath("$.errors.fromDate").exists());

            verifyNoInteractions(orderService);
        }
    }
}
