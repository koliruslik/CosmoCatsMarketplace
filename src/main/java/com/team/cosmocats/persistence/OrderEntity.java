package com.team.cosmocats.persistence;

import com.team.cosmocats.model.*;
import jakarta.persistence.*;
import lombok.Getter;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "customer_order")
@Getter
public class OrderEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "order_ids")
    @SequenceGenerator(name = "order_ids", sequenceName = "order_seq", allocationSize = 1)
    private Long id;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<OrderLineEntity> items = new ArrayList<>();

    protected OrderEntity() { }

    public OrderEntity(Order order) {
        status = order.getStatus();
        createdAt = order.getCreatedAt();
        items.addAll(order.getItems().stream().map(item -> new OrderLineEntity(this, item)).toList());
    }

    public Order toDomain() {
        return new Order(id, items.stream().map(OrderLineEntity::toDomain).toList(), status, createdAt);
    }

    public void setStatus(OrderStatus status) {
        var order = toDomain();
        if (status == OrderStatus.PAID) {
            order.markAsPaid();
        } else if (status == OrderStatus.CANCELLED) {
            order.cancel();
        } else {
            throw new IllegalArgumentException("Orders cannot return to CREATED");
        }
        this.status = order.getStatus();
    }
}
