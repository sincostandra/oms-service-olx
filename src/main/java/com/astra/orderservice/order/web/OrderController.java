package com.astra.orderservice.order.web;

import com.astra.orderservice.order.domain.Order;
import com.astra.orderservice.order.service.OrderService;
import com.astra.orderservice.order.web.dto.CreateOrderRequest;
import com.astra.orderservice.order.web.dto.OrderResponse;
import com.astra.orderservice.order.web.dto.StatusChangeRequest;
import com.astra.orderservice.order.web.dto.UpdateOrderRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService service;
    private final OrderMapper mapper;

    public OrderController(OrderService service, OrderMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) {
        Order created = service.create(request.customerName(), mapper.toLineItems(request.items()));
        OrderResponse body = mapper.toResponse(created);
        return ResponseEntity.created(URI.create("/api/orders/" + created.getId())).body(body);
    }

    @GetMapping("/{id}")
    public OrderResponse getById(@PathVariable UUID id) {
        return mapper.toResponse(service.getById(id));
    }

    @GetMapping
    public Page<OrderResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "newest") String sort) {
        return service.list(sort, page, size).map(mapper::toResponse);
    }

    @PutMapping("/{id}")
    public OrderResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateOrderRequest request) {
        Order updated = service.update(id, request.customerName(), mapper.toLineItems(request.items()));
        return mapper.toResponse(updated);
    }

    @PostMapping("/{id}/status")
    public OrderResponse changeStatus(@PathVariable UUID id,
            @Valid @RequestBody StatusChangeRequest request) {
        Order updated = service.changeStatus(id, request.status(), request.reason());
        return mapper.toResponse(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
