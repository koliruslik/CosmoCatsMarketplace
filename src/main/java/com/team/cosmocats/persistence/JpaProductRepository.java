package com.team.cosmocats.persistence;

import com.team.cosmocats.model.Product;
import com.team.cosmocats.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JpaProductRepository implements ProductRepository {
    private final ProductJpaRepository repository;

    public Optional<Product> findById(Long id) {
        return repository.findById(id);
    }

    public List<Product> findAll(int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by("id"));
        if (pageable.getOffset() > Integer.MAX_VALUE) {
            return List.of();
        }
        return repository.findAll(pageable).getContent();
    }

    public long count() {
        return repository.count();
    }

    public Product save(Product product) {
        return repository.save(product);
    }

    public void deleteById(Long id) {
        repository.deleteById(id);
    }
}
