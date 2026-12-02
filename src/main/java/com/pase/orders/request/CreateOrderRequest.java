package com.pase.orders.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
        @NotBlank @Size(max = 255) String origin,
        @NotBlank @Size(max = 255) String destination
) {
}
