package com.pase.orders.request;

import com.pase.orders.entity.OrderStatus;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private static Set<String> invalidFields(Object target) {
        return validator.validate(target).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(java.util.stream.Collectors.toSet());
    }

    @Nested
    @DisplayName("CreateOrderRequest")
    class CreateOrder {

        @Test
        void validRequestHasNoViolations() {
            assertThat(invalidFields(new CreateOrderRequest("Lima", "Cusco"))).isEmpty();
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\t"})
        void blankOriginIsRejected(String origin) {
            assertThat(invalidFields(new CreateOrderRequest(origin, "Cusco"))).containsExactly("origin");
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void blankDestinationIsRejected(String destination) {
            assertThat(invalidFields(new CreateOrderRequest("Lima", destination))).containsExactly("destination");
        }

        @Test
        void maxLengthIs255() {
            assertThat(invalidFields(new CreateOrderRequest("x".repeat(255), "y".repeat(255)))).isEmpty();
            assertThat(invalidFields(new CreateOrderRequest("x".repeat(256), "y".repeat(256))))
                    .containsExactlyInAnyOrder("origin", "destination");
        }
    }

    @Nested
    @DisplayName("UpdateOrderStatusRequest")
    class UpdateStatus {

        @Test
        void statusIsRequired() {
            assertThat(invalidFields(new UpdateOrderStatusRequest(null))).containsExactly("status");
        }

        @Test
        void validStatusHasNoViolations() {
            assertThat(invalidFields(new UpdateOrderStatusRequest(OrderStatus.DELIVERED))).isEmpty();
        }
    }

    @Nested
    @DisplayName("OrderFilterRequest")
    class Filter {

        private final LocalDate today = LocalDate.of(2026, 12, 1);

        @Test
        void emptyFilterIsValid() {
            OrderFilterRequest filter = new OrderFilterRequest(null, null, null, null, null);
            assertThat(filter.isDateRangeValid()).isTrue();
            assertThat(invalidFields(filter)).isEmpty();
        }

        @Test
        void onlyFromDateIsValid() {
            assertThat(new OrderFilterRequest(null, today, null, null, null).isDateRangeValid()).isTrue();
        }

        @Test
        void onlyToDateIsValid() {
            assertThat(new OrderFilterRequest(null, null, today, null, null).isDateRangeValid()).isTrue();
        }

        @Test
        void sameDayRangeIsValid() {
            assertThat(new OrderFilterRequest(null, today, today, null, null).isDateRangeValid()).isTrue();
        }

        @Test
        void ascendingRangeIsValid() {
            assertThat(new OrderFilterRequest(null, today, today.plusDays(3), null, null).isDateRangeValid()).isTrue();
        }

        @Test
        void fromAfterToIsRejected() {
            OrderFilterRequest filter = new OrderFilterRequest(null, today.plusDays(1), today, null, null);

            assertThat(filter.isDateRangeValid()).isFalse();
            assertThat(validator.validate(filter))
                    .singleElement()
                    .satisfies(v -> {
                        assertThat(v.getPropertyPath()).hasToString("dateRangeValid");
                        assertThat(v.getMessage()).isEqualTo("fromDate must be before or equal to toDate");
                    });
        }
    }
}
