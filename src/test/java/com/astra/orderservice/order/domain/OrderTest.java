package com.astra.orderservice.order.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderTest {

    @Test
    void totalIsSumOfLineTotals() {
        Order order = new Order("Alice", List.of(
                new LineItem("Apple", 3, new BigDecimal("0.50")),
                new LineItem("Bread", 1, new BigDecimal("2.20"))));

        assertThat(order.getTotalAmount()).isEqualByComparingTo("3.70");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    @Test
    void totalIsRoundedHalfUpToTwoDecimals() {
        Order order = new Order("Bob", List.of(
                new LineItem("Widget", 3, new BigDecimal("0.333"))));

        assertThat(order.getTotalAmount()).isEqualByComparingTo("1.00");
        assertThat(order.getTotalAmount().scale()).isEqualTo(2);
    }

    @Test
    void replaceItemsRecomputesTotal() {
        Order order = new Order("Carol", List.of(new LineItem("A", 1, new BigDecimal("1.00"))));
        order.replaceItems(List.of(new LineItem("B", 2, new BigDecimal("2.50"))));

        assertThat(order.getTotalAmount()).isEqualByComparingTo("5.00");
    }
}
