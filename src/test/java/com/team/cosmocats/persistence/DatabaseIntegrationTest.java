package com.team.cosmocats.persistence;

import com.team.cosmocats.PostgresTestSupport;
import com.team.cosmocats.dto.*;
import com.team.cosmocats.model.*;
import com.team.cosmocats.service.*;
import com.team.cosmocats.mapper.ProductMapperImpl;
import com.team.cosmocats.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JpaProductRepository.class, JpaCategoryRepository.class, ProductServiceImpl.class,
        ProductMapperImpl.class, CategoryService.class, OrderService.class})
class DatabaseIntegrationTest extends PostgresTestSupport {
    @Autowired CategoryService categories;
    @Autowired ProductService products;
    @Autowired OrderService orders;
    @Autowired EntityManager entityManager;
    @Autowired ProductJpaRepository productRepository;
    @Autowired CategoryJpaRepository categoryRepository;

    @Test
    void persistsCrudAndOrderSnapshotsAcrossPersistenceContextClears() {
        var category = categories.create("Orbital equipment");
        assertThat(categories.list()).extracting(CategoryResponse::id).contains(category.id());
        assertThat(categories.update(category.id(), "Updated equipment").name()).isEqualTo("Updated equipment");
        var product = products.createProduct(new ProductDraft("Jetpack", new BigDecimal("10.25"), category.id()));
        var order = orders.create(new OrderRequest(List.of(new OrderRequest.Item(product.getId(), 2))));
        entityManager.flush();
        entityManager.clear();
        assertThat(categories.get(category.id()).name()).isEqualTo("Updated equipment");
        assertThat(products.getProducts(0, 10).content()).hasSize(1);
        assertThat(products.getProducts(Integer.MAX_VALUE, 100).content()).isEmpty();
        assertThat(orders.get(order.getId()).getTotalPrice()).isEqualByComparingTo("20.50");
        products.updateProduct(product.getId(), new ProductDraft("New jetpack", new BigDecimal("99.00"), category.id()));
        entityManager.flush();
        entityManager.clear();
        assertThat(products.getProductById(product.getId()).getName()).isEqualTo("New jetpack");
        assertThat(products.getProductById(product.getId()).getPrice()).isEqualByComparingTo("99.00");
        assertThat(orders.get(order.getId()).getItems().get(0).getProductName()).isEqualTo("Jetpack");
        assertThat(orders.list()).hasSize(1);
        assertThat(orders.updateStatus(order.getId(), OrderStatus.PAID).getStatus()).isEqualTo(OrderStatus.PAID);
        entityManager.flush();
        entityManager.clear();
        assertThat(orders.get(order.getId()).getStatus()).isEqualTo(OrderStatus.PAID);
        assertThatThrownBy(() -> orders.updateStatus(order.getId(), OrderStatus.CANCELLED)).isInstanceOf(IllegalStateException.class);
        orders.delete(order.getId());
        entityManager.flush();
        products.deleteProduct(product.getId());
        entityManager.flush();
        categories.delete(category.id());
        entityManager.flush();
        entityManager.clear();
        assertThat(orders.list()).isEmpty();
        assertThat(productRepository.findById(product.getId())).isEmpty();
        assertThat(categoryRepository.findById(category.id())).isEmpty();
    }

    @Test
    @org.springframework.transaction.annotation.Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void mapsProductsAfterServiceTransactionsClose() {
        var product = products.createProduct(new ProductDraft("Detached food", BigDecimal.ONE, 1L));
        var mapper = new ProductMapperImpl();
        try {
            assertThat(mapper.toResponse(products.getProductById(product.getId())).category().name()).isNotBlank();
            assertThat(mapper.toResponse(products.getProducts(0, 100)).content())
                    .anySatisfy(response -> {
                        assertThat(response.id()).isEqualTo(product.getId());
                        assertThat(response.category().name()).isNotBlank();
                    });
            var updated = products.updateProduct(product.getId(), new ProductDraft("Detached update", BigDecimal.TEN, 1L));
            assertThat(mapper.toResponse(updated).category().name()).isNotBlank();
        } finally {
            products.deleteProduct(product.getId());
        }
    }

    @Test
    void cancelsCreatedOrderAndRejectsResetAndMissingResources() {
        var product = products.createProduct(new ProductDraft("Moon food", BigDecimal.ONE, 1L));
        var order = orders.create(new OrderRequest(List.of(new OrderRequest.Item(product.getId(), 1))));
        assertThat(orders.updateStatus(order.getId(), OrderStatus.CANCELLED).getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThatThrownBy(() -> orders.updateStatus(order.getId(), OrderStatus.CREATED)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> orders.get(-1L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> categories.get(-1L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> orders.create(new OrderRequest(List.of(new OrderRequest.Item(-1L, 1)))))
                .isInstanceOf(com.team.cosmocats.exception.ProductNotFoundException.class);
    }

    @Test
    void databaseRejectsDuplicateCategoryNames() {
        categories.create("Unique category");
        entityManager.flush();
        assertThatThrownBy(() -> { categories.create("Unique category"); entityManager.flush(); })
                .isInstanceOf(jakarta.persistence.PersistenceException.class);
    }

    @Test
    void databaseRejectsDuplicateProductNamesWithinCategory() {
        products.createProduct(new ProductDraft("Unique food", BigDecimal.ONE, 1L));
        entityManager.flush();
        assertThatThrownBy(() -> { products.createProduct(new ProductDraft("Unique food", BigDecimal.TEN, 1L)); entityManager.flush(); })
                .isInstanceOf(jakarta.persistence.PersistenceException.class);
    }

    @Test
    void databaseRejectsDeletingReferencedCategory() {
        products.createProduct(new ProductDraft("Referenced food", BigDecimal.ONE, 1L));
        entityManager.flush();
        entityManager.clear();
        assertThatThrownBy(() -> { categories.delete(1L); entityManager.flush(); })
                .isInstanceOf(jakarta.persistence.PersistenceException.class);
    }
}
