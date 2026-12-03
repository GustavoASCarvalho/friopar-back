package com.friopar.back.admin;

import com.friopar.back.checkout.CheckoutItemRequest;
import java.util.List;

public record AdminSaleRequest(
    String customerName,
    String customerDocument,
    List<CheckoutItemRequest> catalogItems,
    List<CustomSaleItemRequest> customItems
) {}
