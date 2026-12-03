package com.friopar.back.shipping;

import java.math.BigDecimal;

public record MelhorEnvioProductItem(
    String productId,
    Integer widthCm,
    Integer heightCm,
    Integer lengthCm,
    BigDecimal weightKg,
    BigDecimal insuranceValue,
    int quantity
) {}
