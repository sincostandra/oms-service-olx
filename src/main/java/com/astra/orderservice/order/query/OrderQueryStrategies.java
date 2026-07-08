package com.astra.orderservice.order.query;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Resolves a {@code ?sort=} value to its strategy; collects all strategy beans by key. */
@Component
public class OrderQueryStrategies {

    private final Map<String, OrderQueryStrategy> byKey;

    public OrderQueryStrategies(List<OrderQueryStrategy> strategies) {
        this.byKey = strategies.stream()
                .collect(Collectors.toMap(OrderQueryStrategy::key, Function.identity()));
    }

    public OrderQueryStrategy resolve(String key) {
        OrderQueryStrategy strategy = byKey.get(key);
        if (strategy == null) {
            throw new IllegalArgumentException(
                    "Unknown sort option '" + key + "'. Supported: " + byKey.keySet());
        }
        return strategy;
    }
}
