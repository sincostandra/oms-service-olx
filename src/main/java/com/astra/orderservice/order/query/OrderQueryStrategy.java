package com.astra.orderservice.order.query;

import com.astra.orderservice.order.domain.Order;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

/**
 * One list-ordering rule: a filter and a sort. Adding a new ordering option means
 * adding one implementation as a Spring bean; existing rules and the service are
 * untouched.
 */
public interface OrderQueryStrategy {

    /** The public {@code ?sort=} value that selects this strategy. */
    String key();

    /** Filter applied before sorting; unrestricted if the whole set is in scope. */
    Specification<Order> filter();

    Sort sort();
}
