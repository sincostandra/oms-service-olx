package com.astra.orderservice.order.domain;

import com.astra.orderservice.common.MissingTransitionDataException;
import org.springframework.stereotype.Component;

/** Cancelling an order requires a non-blank reason. */
@Component
public class CancelRequiresReason implements TransitionRule {

    @Override
    public OrderStatus target() {
        return OrderStatus.CANCELLED;
    }

    @Override
    public void validate(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new MissingTransitionDataException("A reason is required to cancel an order");
        }
    }
}
