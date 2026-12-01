package com.team.cosmocats.mapper;

import com.team.cosmocats.dto.CategoryResponse;
import com.team.cosmocats.dto.CreateProductRequest;
import com.team.cosmocats.dto.UpdateProductRequest;
import com.team.cosmocats.dto.ProductPageResponse;
import com.team.cosmocats.model.ProductDraft;
import com.team.cosmocats.model.ProductPage;
import com.team.cosmocats.dto.ProductResponse;
import com.team.cosmocats.model.Category;
import com.team.cosmocats.model.Product;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface ProductMapper {
    ProductResponse toResponse(Product product);

    ProductPageResponse toResponse(ProductPage page);

    ProductDraft toDraft(CreateProductRequest request);

    ProductDraft toDraft(UpdateProductRequest request);

    CategoryResponse toResponse(Category category);
}
