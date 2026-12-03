package com.friopar.back.product;

import java.math.BigDecimal;
import java.util.List;

public record ProductDto(
    String id,
    String code,
    String name,
    String brand,
    String specs,
    BigDecimal price,
    BigDecimal oldPrice,
    boolean inStock,
    Integer stockQuantity,
    String imageUrl,
    List<ProductImageDto> gallery,
    String category,
    boolean hidden,
    boolean featured,
    Integer featuredOrder,
    String note,
    BigDecimal weightKg,
    Integer widthCm,
    Integer heightCm,
    Integer lengthCm,
    String ncm
) {}
