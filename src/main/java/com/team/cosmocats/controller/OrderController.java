package com.team.cosmocats.controller;

import com.team.cosmocats.dto.*;
import com.team.cosmocats.model.Order;
import com.team.cosmocats.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService service;
    @GetMapping
    public List<Order> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public Order get(@PathVariable @Positive Long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<Order> create(@RequestBody @Valid OrderRequest request) {
        var result = service.create(request);
        return ResponseEntity.created(URI.create("/api/v1/orders/" + result.getId())).body(result);
    }

    @PutMapping("/{id}")
    public Order update(@PathVariable @Positive Long id, @RequestBody @Valid OrderStatusRequest request) {
        return service.updateStatus(id, request.status());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
