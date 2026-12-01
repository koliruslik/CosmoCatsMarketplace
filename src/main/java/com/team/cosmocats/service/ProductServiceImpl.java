package com.team.cosmocats.service;

import com.team.cosmocats.exception.CategoryNotFoundException;
import com.team.cosmocats.exception.ProductNotFoundException;
import com.team.cosmocats.model.Product;
import com.team.cosmocats.model.ProductDraft;
import com.team.cosmocats.model.ProductPage;
import com.team.cosmocats.repository.CategoryRepository;
import com.team.cosmocats.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Override
    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Override
    public ProductPage getProducts(int page, int size) {
        var products = productRepository.findAll(page, size);
        long totalElements = productRepository.count();
        int totalPages = (int) Math.ceil((double) totalElements / size);
        return new ProductPage(products, page, size, totalElements, totalPages);
    }

    @Override
    @Transactional
    @PreAuthorize("hasAuthority('SCOPE_marketplace:write')")
    public Product createProduct(ProductDraft draft) {
        var category = categoryRepository.findById(draft.categoryId())
                .orElseThrow(() -> new CategoryNotFoundException(draft.categoryId()));
        return productRepository.save(new Product(draft.name(), draft.price(), category));
    }

    @Override
    @Transactional
    @PreAuthorize("hasAuthority('SCOPE_marketplace:write')")
    public Product updateProduct(Long id, ProductDraft draft) {
        getProductById(id);
        var category = categoryRepository.findById(draft.categoryId())
                .orElseThrow(() -> new CategoryNotFoundException(draft.categoryId()));
        var replacement = new Product(id, draft.name(), draft.price(), category);
        return productRepository.save(replacement);
    }

    @Override
    @Transactional
    @PreAuthorize("hasAuthority('SCOPE_marketplace:write')")
    public void deleteProduct(Long id) {
        productRepository.deleteById(id);
    }
}
