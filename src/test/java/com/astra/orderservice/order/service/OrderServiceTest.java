package com.astra.orderservice.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
}
