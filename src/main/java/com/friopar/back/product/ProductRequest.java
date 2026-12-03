package com.friopar.back.product;

import java.math.BigDecimal;

public record ProductRequest(
    String code,
    String name,
    String brand,
    String specs,
    BigDecimal price,
    BigDecimal oldPrice,
    boolean inStock,
    Integer stockQuantity,
    String imageUrl,
    String categoryName,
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
