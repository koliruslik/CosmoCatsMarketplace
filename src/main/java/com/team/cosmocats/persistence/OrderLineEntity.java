package com.team.cosmocats.persistence;

import com.team.cosmocats.model.OrderItem;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "order_item")
public class OrderLineEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "order_item_ids")
    @SequenceGenerator(name = "order_item_ids", sequenceName = "order_item_seq", allocationSize = 1)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private OrderEntity order;
    @Column(name = "product_id", nullable = false)
    private Long productId;
    @Column(name = "product_name", nullable = false)
    private String productName;
    @Column(name = "unit_price", nullable = false, precision = 19, scale = 2)
    private BigDecimal unitPrice;
    @Column(nullable = false)
    private int quantity;

    protected OrderLineEntity() { }

    public OrderLineEntity(OrderEntity order, OrderItem item) {
        this.order = order;
        productId = item.getProductId();
        productName = item.getProductName();
        unitPrice = item.getUnitPrice();
        quantity = item.getQuantity();
    }

    public OrderItem toDomain() {
        return new OrderItem(productId, productName, unitPrice, quantity);
    }
}
