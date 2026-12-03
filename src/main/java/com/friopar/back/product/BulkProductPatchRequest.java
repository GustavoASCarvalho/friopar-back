package com.friopar.back.product;

import java.math.BigDecimal;
import java.util.List;

public record BulkProductPatchRequest(List<Item> items) {

    public record Item(String id, BigDecimal price, Integer stockQuantity, Boolean hidden) {}
}
