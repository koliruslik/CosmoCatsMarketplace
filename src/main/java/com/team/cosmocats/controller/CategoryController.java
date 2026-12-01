package com.team.cosmocats.controller;

import com.team.cosmocats.dto.*;
import com.team.cosmocats.service.CategoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {
    private final CategoryService service;
    @GetMapping
    public List<CategoryResponse> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public CategoryResponse get(@PathVariable @Positive Long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> create(@RequestBody @Valid CategoryRequest request) {
        var result = service.create(request.name());
        return ResponseEntity.created(URI.create("/api/v1/categories/" + result.id())).body(result);
    }

    @PutMapping("/{id}")
    public CategoryResponse update(@PathVariable @Positive Long id, @RequestBody @Valid CategoryRequest request) {
        return service.update(id, request.name());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
