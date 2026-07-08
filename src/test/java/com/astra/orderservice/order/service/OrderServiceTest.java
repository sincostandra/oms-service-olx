package com.astra.orderservice.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.astra.orderservice.common.OrderNotFoundException;
import com.astra.orderservice.order.domain.LineItem;
import com.astra.orderservice.order.domain.Order;
import com.astra.orderservice.repository.OrderRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository repository;

    @InjectMocks
    private OrderService service;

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
}
