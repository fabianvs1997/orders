package com.pase.orders.repository;

import com.pase.orders.entity.Order;
import com.pase.orders.request.OrderFilterRequest;
import org.springframework.data.jpa.domain.Specification;

import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class OrderSpecifications {

    private OrderSpecifications() {
    }

    public static Specification<Order> fromFilter(OrderFilterRequest filter) {
        List<Specification<Order>> specs = new ArrayList<>();

        if (filter.status() != null) {
            specs.add((root, query, cb) -> cb.equal(root.get("status"), filter.status()));
        }
        if (filter.fromDate() != null) {
            specs.add((root, query, cb) -> cb.greaterThanOrEqualTo(
                    root.get("createdAt"), filter.fromDate().atStartOfDay().atOffset(ZoneOffset.UTC)));
        }
        if (filter.toDate() != null) {
            specs.add((root, query, cb) -> cb.lessThan(
                    root.get("createdAt"), filter.toDate().plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC)));
        }
        if (hasText(filter.origin())) {
            specs.add(containsIgnoreCase("origin", filter.origin()));
        }
        if (hasText(filter.destination())) {
            specs.add(containsIgnoreCase("destination", filter.destination()));
        }

        return Specification.allOf(specs);
    }

    private static Specification<Order> containsIgnoreCase(String field, String value) {
        String pattern = "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get(field)), pattern);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
