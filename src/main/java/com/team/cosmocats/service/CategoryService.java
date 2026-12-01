package com.team.cosmocats.service;

import com.team.cosmocats.dto.CategoryResponse;
import com.team.cosmocats.exception.ResourceNotFoundException;
import com.team.cosmocats.model.Category;
import com.team.cosmocats.persistence.CategoryJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {
    private final CategoryJpaRepository repository;

    public List<CategoryResponse> list() {
        return repository.findAll(Sort.by("id")).stream().map(this::response).toList();
    }

    public CategoryResponse get(Long id) {
        return response(require(id));
    }

    @Transactional
    public CategoryResponse create(String name) {
        return response(repository.save(new Category(name)));
    }

    @Transactional
    public CategoryResponse update(Long id, String name) {
        var category = require(id);
        category.setName(name);
        return response(category);
    }

    @Transactional
    public void delete(Long id) {
        repository.deleteById(id);
    }

    private Category require(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    private CategoryResponse response(Category category) {
        return new CategoryResponse(category.getId(), category.getName());
    }
}
