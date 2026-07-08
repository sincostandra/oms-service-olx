package com.astra.orderservice.order.domain;

/**
 * A guard for one incoming transition: given the target status is legal, it
 * validates that the accompanying data (e.g. a cancel reason) is present.
 * Add a new guarded transition by adding one implementation as a Spring bean;
 * no existing code changes.
 */
public interface TransitionRule {

    /** The transition target this rule guards. */
    OrderStatus target();

    /** Throws {@link com.astra.orderservice.common.MissingTransitionDataException} if invalid. */
    void validate(String reason);
}
