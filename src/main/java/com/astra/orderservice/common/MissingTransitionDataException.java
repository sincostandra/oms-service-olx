package com.astra.orderservice.common;

/** Thrown when a transition is legal but required accompanying data is missing. */
public class MissingTransitionDataException extends RuntimeException {

    public MissingTransitionDataException(String message) {
        super(message);
    }
}
