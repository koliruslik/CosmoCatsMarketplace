package com.team.cosmocats.service;

import com.team.cosmocats.model.Product;
import com.team.cosmocats.model.ProductDraft;
import com.team.cosmocats.model.ProductPage;

public interface ProductService {
    Product getProductById(Long id);

    ProductPage getProducts(int page, int size);

    Product createProduct(ProductDraft product);

    Product updateProduct(Long id, ProductDraft product);

    void deleteProduct(Long id);
}
