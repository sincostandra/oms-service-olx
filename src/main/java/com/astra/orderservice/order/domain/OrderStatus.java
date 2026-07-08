package com.astra.orderservice.order.domain;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Order lifecycle. Each status declares which statuses it may move to, so the
 * legal transition graph lives in one place and the service stays declarative.
 */
public enum OrderStatus {
    CREATED,
    PAID,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    private Set<OrderStatus> allowed;

    static {
        CREATED.allowed = EnumSet.of(PAID, CANCELLED);
        PAID.allowed = EnumSet.of(SHIPPED, CANCELLED);
        SHIPPED.allowed = EnumSet.of(DELIVERED, CANCELLED);
        DELIVERED.allowed = EnumSet.noneOf(OrderStatus.class);
        CANCELLED.allowed = EnumSet.noneOf(OrderStatus.class);
    }

    public Set<OrderStatus> allowedTransitions() {
        return Collections.unmodifiableSet(allowed);
    }

    public boolean canTransitionTo(OrderStatus target) {
        return allowed.contains(target);
    }

    public boolean isTerminal() {
        return allowed.isEmpty();
    }
}
