package com.astra.orderservice.common;

import com.astra.orderservice.order.domain.OrderStatus;

/** Thrown when a requested status transition is not permitted from the current state. */
public class IllegalOrderStateException extends RuntimeException {

    public IllegalOrderStateException(OrderStatus from, OrderStatus to) {
        super("Cannot transition order from " + from + " to " + to);
    }
}
