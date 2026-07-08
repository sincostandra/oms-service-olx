package com.astra.orderservice.order.query;

import static org.assertj.core.api.Assertions.assertThat;

import com.astra.orderservice.order.domain.LineItem;
import com.astra.orderservice.order.domain.Order;
import com.astra.orderservice.order.domain.OrderStatus;
import com.astra.orderservice.repository.OrderRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;

@DataJpaTest
class OrderQueryStrategyIntegrationTest {

    @Autowired
    private OrderRepository repository;

    @BeforeEach
    void seed() {
        repository.save(order("A", 5));
        repository.save(order("B", 20));
        Order paid = order("C", 10);
        paid.applyStatus(OrderStatus.PAID, null);
        repository.save(paid);
    }

    private Order order(String customer, int quantity) {
        return new Order(customer, List.of(new LineItem("Widget", quantity, new BigDecimal("1.00"))));
    }

    private List<String> customersFor(OrderQueryStrategy strategy) {
        return repository.findAll(strategy.filter(), PageRequest.of(0, 10, strategy.sort()))
                .map(Order::getCustomerName)
                .getContent();
    }

    @Test
    void highestTotalOrdersByTotalDescending() {
        assertThat(customersFor(new HighestTotalStrategy()))
                .containsExactly("B", "C", "A");
    }

    @Test
    void oldestUnpaidExcludesNonCreatedOrders() {
        assertThat(customersFor(new OldestUnpaidStrategy()))
                .containsExactlyInAnyOrder("A", "B");
    }

    @Test
    void newestReturnsAllOrders() {
        assertThat(customersFor(new NewestStrategy()))
                .containsExactlyInAnyOrder("A", "B", "C");
    }
}
