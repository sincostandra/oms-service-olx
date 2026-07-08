package com.astra.orderservice.order.service;

import com.astra.orderservice.order.domain.OrderStatus;
import com.astra.orderservice.order.domain.TransitionRule;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Collects all {@link TransitionRule} beans keyed by their target status, so the
 * service can look up the guard for a transition without knowing the concrete rules.
 */
@Component
public class TransitionRuleRegistry {

    private final Map<OrderStatus, TransitionRule> rulesByTarget;

    public TransitionRuleRegistry(List<TransitionRule> rules) {
        this.rulesByTarget = rules.stream()
                .collect(Collectors.toMap(TransitionRule::target, Function.identity()));
    }

    public Optional<TransitionRule> ruleFor(OrderStatus target) {
        return Optional.ofNullable(rulesByTarget.get(target));
    }
}
