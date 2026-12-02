package com.pase.orders.repository;

import com.pase.orders.entity.Order;
import com.pase.orders.entity.OrderStatus;
import com.pase.orders.request.OrderFilterRequest;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifica que cada campo del filtro se traduzca al predicado JPA correcto,
 * sin necesidad de base de datos.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@SuppressWarnings({"unchecked", "rawtypes"})
class OrderSpecificationsTest {

    @Mock
    private Root<Order> root;
    @Mock
    private CriteriaQuery<?> query;
    @Mock(answer = Answers.RETURNS_MOCKS)
    private CriteriaBuilder cb;
    @Mock
    private Path statusPath;
    @Mock
    private Path createdAtPath;
    @Mock
    private Path originPath;
    @Mock
    private Path destinationPath;
    @Mock
    private Expression lowerOrigin;
    @Mock
    private Expression lowerDestination;

    private final LocalDate day = LocalDate.of(2026, 12, 1);

    @BeforeEach
    void setUp() {
        when(root.get("status")).thenReturn(statusPath);
        when(root.get("createdAt")).thenReturn(createdAtPath);
        when(root.get("origin")).thenReturn(originPath);
        when(root.get("destination")).thenReturn(destinationPath);
        when(cb.lower(originPath)).thenReturn(lowerOrigin);
        when(cb.lower(destinationPath)).thenReturn(lowerDestination);
    }

    private void apply(OrderFilterRequest filter) {
        OrderSpecifications.fromFilter(filter).toPredicate(root, query, cb);
    }

    @Test
    @DisplayName("Filtro vacio no genera ningun predicado")
    void emptyFilter() {
        apply(new OrderFilterRequest(null, null, null, null, null));

        verify(cb, never()).equal(any(), any(Object.class));
        verify(cb, never()).greaterThanOrEqualTo(any(Expression.class), any(Comparable.class));
        verify(cb, never()).lessThan(any(Expression.class), any(Comparable.class));
        verify(cb, never()).like(any(), anyString());
    }

    @Test
    @DisplayName("status genera igualdad exacta")
    void statusFilter() {
        apply(new OrderFilterRequest(OrderStatus.IN_TRANSIT, null, null, null, null));

        verify(cb).equal(statusPath, OrderStatus.IN_TRANSIT);
    }

    @Test
    @DisplayName("fromDate es inclusivo desde el inicio del dia en UTC")
    void fromDateFilter() {
        apply(new OrderFilterRequest(null, day, null, null, null));

        verify(cb).greaterThanOrEqualTo(createdAtPath, OffsetDateTime.of(2026, 12, 1, 0, 0, 0, 0, ZoneOffset.UTC));
        verify(cb, never()).lessThan(any(Expression.class), any(Comparable.class));
    }

    @Test
    @DisplayName("toDate incluye todo el dia (menor que el dia siguiente en UTC)")
    void toDateFilter() {
        apply(new OrderFilterRequest(null, null, day, null, null));

        verify(cb).lessThan(createdAtPath, OffsetDateTime.of(2026, 12, 2, 0, 0, 0, 0, ZoneOffset.UTC));
        verify(cb, never()).greaterThanOrEqualTo(any(Expression.class), any(Comparable.class));
    }

    @Test
    @DisplayName("origin busca por contenido, sin distinguir mayusculas y recortando espacios")
    void originFilter() {
        apply(new OrderFilterRequest(null, null, null, "  LiMa ", null));

        verify(cb).like(lowerOrigin, "%lima%");
    }

    @Test
    @DisplayName("destination busca por contenido, sin distinguir mayusculas")
    void destinationFilter() {
        apply(new OrderFilterRequest(null, null, null, null, "CUSCO"));

        verify(cb).like(lowerDestination, "%cusco%");
    }

    @Test
    @DisplayName("origin y destination en blanco se ignoran")
    void blankTextFiltersAreIgnored() {
        apply(new OrderFilterRequest(null, null, null, "   ", ""));

        verify(cb, never()).like(any(), anyString());
    }

    @Test
    @DisplayName("Todos los filtros se combinan")
    void allFiltersCombined() {
        apply(new OrderFilterRequest(OrderStatus.CREATED, day, day, "lima", "cusco"));

        verify(cb).equal(statusPath, OrderStatus.CREATED);
        verify(cb).greaterThanOrEqualTo(eq(createdAtPath), any(OffsetDateTime.class));
        verify(cb).lessThan(eq(createdAtPath), any(OffsetDateTime.class));
        verify(cb).like(lowerOrigin, "%lima%");
        verify(cb).like(lowerDestination, "%cusco%");
    }
}
