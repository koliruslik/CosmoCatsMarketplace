package com.team.cosmocats.service;

import com.team.cosmocats.dto.OrderRequest;
import com.team.cosmocats.exception.ProductNotFoundException;
import com.team.cosmocats.exception.ResourceNotFoundException;
import com.team.cosmocats.model.*;
import com.team.cosmocats.persistence.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {
    private final OrderJpaRepository repository;
    private final ProductJpaRepository products;

    public List<Order> list() {
        return repository.findAll(Sort.by("id")).stream().map(OrderEntity::toDomain).toList();
    }

    public Order get(Long id) {
        return require(id).toDomain();
    }

    @Transactional
    @PreAuthorize("hasAuthority('SCOPE_marketplace:write')")
    public Order create(OrderRequest request) {
        var items = request.items().stream().map(item -> {
            var product = products.findById(item.productId())
                    .orElseThrow(() -> new ProductNotFoundException(item.productId()));
            return new OrderItem(product.getId(), product.getName(), product.getPrice(), item.quantity());
        }).toList();
        return repository.save(new OrderEntity(new Order(items))).toDomain();
    }

    @Transactional
    @PreAuthorize("hasAuthority('SCOPE_marketplace:write')")
    public Order updateStatus(Long id, OrderStatus status) {
        var entity = require(id);
        entity.setStatus(status);
        return entity.toDomain();
    }

    @Transactional
    @PreAuthorize("hasAuthority('SCOPE_marketplace:write')")
    public void delete(Long id) {
        repository.deleteById(id);
    }

    private OrderEntity require(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order", id));
    }
}
