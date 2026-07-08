package com.astra.orderservice.common;

import com.astra.orderservice.order.domain.OrderStatus;

/** Thrown when items are edited after the order has left the CREATED state. */
public class ItemsImmutableException extends RuntimeException {

    public ItemsImmutableException(OrderStatus status) {
        super("Items cannot be modified once the order is " + status);
    }
}
