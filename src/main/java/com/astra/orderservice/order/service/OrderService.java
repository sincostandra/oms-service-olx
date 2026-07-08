package com.astra.orderservice.order.service;

import com.astra.orderservice.common.IllegalOrderStateException;
import com.astra.orderservice.common.ItemsImmutableException;
import com.astra.orderservice.common.OrderNotFoundException;
import com.astra.orderservice.order.domain.LineItem;
import com.astra.orderservice.order.domain.Order;
import com.astra.orderservice.order.domain.OrderStatus;
import com.astra.orderservice.order.query.OrderQueryStrategies;
import com.astra.orderservice.order.query.OrderQueryStrategy;
import com.astra.orderservice.repository.OrderRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository repository;
    private final TransitionRuleRegistry transitionRules;
    private final OrderQueryStrategies queryStrategies;

    public OrderService(OrderRepository repository, TransitionRuleRegistry transitionRules,
            OrderQueryStrategies queryStrategies) {
        this.repository = repository;
        this.transitionRules = transitionRules;
        this.queryStrategies = queryStrategies;
    }

    @Transactional
    public Order create(String customerName, List<LineItem> items) {
        return repository.save(new Order(customerName, items));
    }

    @Transactional(readOnly = true)
    public Order getById(UUID id) {
        return repository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }

    @Transactional
    public Order update(UUID id, String customerName, List<LineItem> items) {
        Order order = getById(id);
        order.setCustomerName(customerName);
        if (!order.hasSameItemsAs(items)) {
            if (!order.isItemsEditable()) {
                throw new ItemsImmutableException(order.getStatus());
            }
            order.replaceItems(items);
        }
        return repository.save(order);
    }

    @Transactional
    public Order changeStatus(UUID id, OrderStatus target, String reason) {
        Order order = getById(id);
        if (!order.getStatus().canTransitionTo(target)) {
            throw new IllegalOrderStateException(order.getStatus(), target);
        }
        transitionRules.ruleFor(target).ifPresent(rule -> rule.validate(reason));
        order.applyStatus(target, reason);
        return repository.save(order);
    }

    @Transactional
    public void delete(UUID id) {
        if (!repository.existsById(id)) {
            throw new OrderNotFoundException(id);
        }
        repository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public Page<Order> list(String sortKey, int page, int size) {
        OrderQueryStrategy strategy = queryStrategies.resolve(sortKey);
        Pageable pageable = PageRequest.of(page, size, strategy.sort());
        return repository.findAll(strategy.filter(), pageable);
    }
}
