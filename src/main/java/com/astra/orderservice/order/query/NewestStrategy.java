package com.astra.orderservice.order.query;

import com.astra.orderservice.order.domain.Order;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

/** Most recently created first. The default ordering. */
@Component
public class NewestStrategy implements OrderQueryStrategy {

    @Override
    public String key() {
        return "newest";
    }

    @Override
    public Specification<Order> filter() {
        return (root, query, cb) -> cb.conjunction();
    }

    @Override
    public Sort sort() {
        return Sort.by(Sort.Direction.DESC, "createdAt");
    }
}
