package com.friopar.back.order;

import java.math.BigDecimal;

public record OrderItemDto(
    String productId,
    String productName,
    int quantity,
    BigDecimal unitPrice,
    String imageUrl
) {}
