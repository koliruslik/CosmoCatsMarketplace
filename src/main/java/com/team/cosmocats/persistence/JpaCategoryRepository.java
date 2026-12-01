package com.team.cosmocats.persistence;

import com.team.cosmocats.model.Category;
import com.team.cosmocats.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JpaCategoryRepository implements CategoryRepository {
    private final CategoryJpaRepository repository;
    public Optional<Category> findById(Long id) {
        return repository.findById(id);
    }
}
