package com.team.cosmocats.mapper;

import com.team.cosmocats.dto.CategoryResponse;
import com.team.cosmocats.dto.CreateProductRequest;
import com.team.cosmocats.dto.UpdateProductRequest;
import com.team.cosmocats.model.ProductDraft;
import com.team.cosmocats.model.ProductPage;
import java.util.List;
import com.team.cosmocats.dto.ProductResponse;
import com.team.cosmocats.model.Category;
import com.team.cosmocats.model.Product;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ProductMapperTest {
    private final ProductMapper mapper = Mappers.getMapper(ProductMapper.class);

    @Test
    void mapsProductWithNestedCategory() {
        var category = new Category(1L, "Food");
        var product = new Product(7L, "Tuna", new BigDecimal("12.50"), category);

        assertThat(mapper.toResponse(product)).isEqualTo(new ProductResponse(
                7L, "Tuna", new BigDecimal("12.50"), new CategoryResponse(1L, "Food")));
    }

    @Test
    void mapsCategory() {
        assertThat(mapper.toResponse(new Category(2L, "Toys")))
                .isEqualTo(new CategoryResponse(2L, "Toys"));
    }

    @Test
    void mapsWriteRequestsToDomainDrafts() {
        var draft = new ProductDraft("Tuna", BigDecimal.ONE, 1L);
        assertThat(mapper.toDraft(new CreateProductRequest("Tuna", BigDecimal.ONE, 1L))).isEqualTo(draft);
        assertThat(mapper.toDraft(new UpdateProductRequest("Tuna", BigDecimal.ONE, 1L))).isEqualTo(draft);
    }

    @Test
    void mapsDomainPage() {
        var product = new Product(7L, "Tuna", BigDecimal.ONE, new Category(1L, "Food"));
        var response = mapper.toResponse(new ProductPage(List.of(product), 2, 5, 11, 3));
        assertThat(response.content()).containsExactly(mapper.toResponse(product));
        assertThat(response.page()).isEqualTo(2);
        assertThat(response.size()).isEqualTo(5);
        assertThat(response.totalElements()).isEqualTo(11);
        assertThat(response.totalPages()).isEqualTo(3);
        assertThat(mapper.toResponse(new ProductPage(null, 0, 20, 0, 0)).content()).isNull();
    }

    @Test
    void preservesNullInputs() {
        assertThat(mapper.toResponse((Product) null)).isNull();
        assertThat(mapper.toResponse((ProductPage) null)).isNull();
        assertThat(mapper.toDraft((CreateProductRequest) null)).isNull();
        assertThat(mapper.toDraft((UpdateProductRequest) null)).isNull();
        assertThat(mapper.toResponse((Category) null)).isNull();
    }
}
