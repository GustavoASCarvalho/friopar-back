package com.friopar.back.product;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public ProductDto toDto(Product product) {
        return new ProductDto(
            product.getId(),
            product.getCode(),
            product.getName(),
            product.getBrand(),
            product.getSpecs(),
            product.getPrice(),
            product.getOldPrice(),
            product.isInStock(),
            product.getStockQuantity(),
            product.getImageUrl(),
            List.of(),
            product.getCategoryName(),
            product.isHidden(),
            product.isFeatured(),
            product.getFeaturedOrder(),
            product.getNote(),
            product.getWeightKg(),
            product.getWidthCm(),
            product.getHeightCm(),
            product.getLengthCm(),
            product.getNcm()
        );
    }
}
