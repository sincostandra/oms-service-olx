package com.astra.orderservice.order.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order {

    /** Currency scale for all monetary values; single implicit currency. */
    private static final int MONEY_SCALE = 2;

    @Id
    private UUID id;

    @Column(nullable = false)
    private String customerName;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "order_items", joinColumns = @JoinColumn(name = "order_id"))
    private List<LineItem> items = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(nullable = false, precision = 19, scale = MONEY_SCALE)
    private BigDecimal totalAmount;

    private String cancelReason;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected Order() {
    }

    public Order(String customerName, List<LineItem> items) {
        this.id = UUID.randomUUID();
        this.customerName = customerName;
        this.status = OrderStatus.CREATED;
        replaceItems(items);
    }

    /** Replaces line items and recomputes the server-owned total. */
    public void replaceItems(List<LineItem> newItems) {
        this.items = new ArrayList<>(newItems);
        recomputeTotal();
    }

    private void recomputeTotal() {
        this.totalAmount = items.stream()
                .map(LineItem::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    /** True if the given items match the current items in order, quantity and price. */
    public boolean hasSameItemsAs(List<LineItem> candidate) {
        if (candidate.size() != items.size()) {
            return false;
        }
        for (int i = 0; i < items.size(); i++) {
            LineItem current = items.get(i);
            LineItem other = candidate.get(i);
            if (!current.getProductName().equals(other.getProductName())
                    || current.getQuantity() != other.getQuantity()
                    || current.getUnitPrice().compareTo(other.getUnitPrice()) != 0) {
                return false;
            }
        }
        return true;
    }

    public boolean isItemsEditable() {
        return status == OrderStatus.CREATED;
    }

    /** Applies a status change; caller is responsible for legality/rule checks. */
    public void applyStatus(OrderStatus target, String reason) {
        this.status = target;
        if (target == OrderStatus.CANCELLED) {
            this.cancelReason = reason;
        }
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public List<LineItem> getItems() {
        return List.copyOf(items);
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
