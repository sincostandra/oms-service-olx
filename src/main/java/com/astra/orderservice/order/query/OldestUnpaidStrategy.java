package com.astra.orderservice.order.query;

import com.astra.orderservice.order.domain.Order;
import com.astra.orderservice.order.domain.OrderStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

/** Orders still awaiting payment (status CREATED), oldest first. */
@Component
public class OldestUnpaidStrategy implements OrderQueryStrategy {

    @Override
    public String key() {
        return "oldest_unpaid";
    }

    @Override
    public Specification<Order> filter() {
        return (root, query, cb) -> cb.equal(root.get("status"), OrderStatus.CREATED);
    }

    @Override
    public Sort sort() {
        return Sort.by(Sort.Direction.ASC, "createdAt");
    }
}
