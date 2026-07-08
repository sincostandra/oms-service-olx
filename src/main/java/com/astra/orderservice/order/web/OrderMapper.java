package com.astra.orderservice.order.web;

import com.astra.orderservice.order.domain.LineItem;
import com.astra.orderservice.order.domain.Order;
import com.astra.orderservice.order.web.dto.LineItemDto;
import com.astra.orderservice.order.web.dto.OrderResponse;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    public List<LineItem> toLineItems(List<LineItemDto> dtos) {
        return dtos.stream()
                .map(d -> new LineItem(d.productName(), d.quantity(), d.unitPrice()))
                .toList();
    }

    public OrderResponse toResponse(Order order) {
        List<LineItemDto> items = order.getItems().stream()
                .map(i -> new LineItemDto(i.getProductName(), i.getQuantity(), i.getUnitPrice()))
                .toList();
        return new OrderResponse(
                order.getId(),
                order.getCustomerName(),
                items,
                order.getStatus().name(),
                order.getTotalAmount(),
                order.getCancelReason(),
                order.getCreatedAt(),
                order.getUpdatedAt());
    }
}
