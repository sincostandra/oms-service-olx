package com.astra.orderservice.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.astra.orderservice.common.IllegalOrderStateException;
import com.astra.orderservice.common.ItemsImmutableException;
import com.astra.orderservice.common.MissingTransitionDataException;
import com.astra.orderservice.common.OrderNotFoundException;
import com.astra.orderservice.order.domain.CancelRequiresReason;
import com.astra.orderservice.order.domain.LineItem;
import com.astra.orderservice.order.domain.Order;
import com.astra.orderservice.order.domain.OrderStatus;
import com.astra.orderservice.order.query.HighestTotalStrategy;
import com.astra.orderservice.order.query.NewestStrategy;
import com.astra.orderservice.order.query.OldestUnpaidStrategy;
import com.astra.orderservice.order.query.OrderQueryStrategies;
import com.astra.orderservice.repository.OrderRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository repository;

    private OrderService service;

    @BeforeEach
    void setUp() {
        TransitionRuleRegistry rules = new TransitionRuleRegistry(List.of(new CancelRequiresReason()));
        OrderQueryStrategies strategies = new OrderQueryStrategies(List.of(
                new NewestStrategy(), new HighestTotalStrategy(), new OldestUnpaidStrategy()));
        service = new OrderService(repository, rules, strategies);
    }

    @Test
    void createPersistsOrderWithComputedTotal() {
        when(repository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = service.create("Alice",
                List.of(new LineItem("Apple", 3, new BigDecimal("0.50"))));

        assertThat(result.getTotalAmount()).isEqualByComparingTo("1.50");
        assertThat(result.getCustomerName()).isEqualTo("Alice");
    }

    @Test
    void getByIdThrowsWhenMissing() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(id))
                .isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void updateChangesFieldsAndRecomputesTotal() {
        Order existing = new Order("Alice", List.of(new LineItem("Apple", 1, new BigDecimal("0.50"))));
        when(repository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(repository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = service.update(existing.getId(), "Bob",
                List.of(new LineItem("Bread", 2, new BigDecimal("2.20"))));

        assertThat(result.getCustomerName()).isEqualTo("Bob");
        assertThat(result.getTotalAmount()).isEqualByComparingTo("4.40");
    }

    @Test
    void updateThrowsWhenMissing() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(id, "Bob", List.of()))
                .isInstanceOf(OrderNotFoundException.class);
    }

    @Test
    void deleteThrowsWhenMissing() {
        UUID id = UUID.randomUUID();
        when(repository.existsById(id)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(OrderNotFoundException.class);
        verify(repository, never()).deleteById(id);
    }

    @Test
    void deleteRemovesExisting() {
        UUID id = UUID.randomUUID();
        when(repository.existsById(id)).thenReturn(true);

        service.delete(id);

        verify(repository).deleteById(id);
    }

    @Test
    void changeStatusAppliesLegalTransition() {
        Order order = new Order("Alice", List.of(new LineItem("Apple", 1, new BigDecimal("1.00"))));
        when(repository.findById(order.getId())).thenReturn(Optional.of(order));
        when(repository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = service.changeStatus(order.getId(), OrderStatus.PAID, null);

        assertThat(result.getStatus()).isEqualTo(OrderStatus.PAID);
    }

    @Test
    void changeStatusRejectsIllegalTransition() {
        Order order = new Order("Alice", List.of(new LineItem("Apple", 1, new BigDecimal("1.00"))));
        when(repository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.changeStatus(order.getId(), OrderStatus.SHIPPED, null))
                .isInstanceOf(IllegalOrderStateException.class);
    }

    @Test
    void cancelRequiresReason() {
        Order order = new Order("Alice", List.of(new LineItem("Apple", 1, new BigDecimal("1.00"))));
        when(repository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.changeStatus(order.getId(), OrderStatus.CANCELLED, "  "))
                .isInstanceOf(MissingTransitionDataException.class);
    }

    @Test
    void listResolvesKnownSortStrategy() {
        when(repository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(Page.empty());

        service.list("highest_total", 0, 20);

        verify(repository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void listRejectsUnknownSort() {
        assertThatThrownBy(() -> service.list("cheapest", 0, 20))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void itemsAreImmutableAfterPaid() {
        Order order = new Order("Alice", List.of(new LineItem("Apple", 1, new BigDecimal("1.00"))));
        order.applyStatus(OrderStatus.PAID, null);
        when(repository.findById(order.getId())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.update(order.getId(), "Alice",
                List.of(new LineItem("Banana", 2, new BigDecimal("2.00")))))
                .isInstanceOf(ItemsImmutableException.class);
    }

    @Test
    void customerNameEditableAfterPaidWhenItemsUnchanged() {
        Order order = new Order("Alice", List.of(new LineItem("Apple", 1, new BigDecimal("1.00"))));
        order.applyStatus(OrderStatus.PAID, null);
        when(repository.findById(order.getId())).thenReturn(Optional.of(order));
        when(repository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = service.update(order.getId(), "Alice Smith",
                List.of(new LineItem("Apple", 1, new BigDecimal("1.00"))));

        assertThat(result.getCustomerName()).isEqualTo("Alice Smith");
    }

    @Test
    void cancelWithReasonSucceeds() {
        Order order = new Order("Alice", List.of(new LineItem("Apple", 1, new BigDecimal("1.00"))));
        when(repository.findById(order.getId())).thenReturn(Optional.of(order));
        when(repository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = service.changeStatus(order.getId(), OrderStatus.CANCELLED, "out of stock");

        assertThat(result.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(result.getCancelReason()).isEqualTo("out of stock");
    }
}
