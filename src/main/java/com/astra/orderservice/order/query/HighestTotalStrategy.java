package com.astra.orderservice.order.query;

import com.astra.orderservice.order.domain.Order;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

/** Largest order total first. */
@Component
public class HighestTotalStrategy implements OrderQueryStrategy {

    @Override
    public String key() {
        return "highest_total";
    }

    @Override
    public Specification<Order> filter() {
        return (root, query, cb) -> cb.conjunction();
    }

    @Override
    public Sort sort() {
        return Sort.by(Sort.Direction.DESC, "totalAmount");
    }
}
