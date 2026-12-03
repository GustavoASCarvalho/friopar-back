package com.friopar.back.admin;

import java.math.BigDecimal;

public record CustomSaleItemRequest(String description, int quantity, BigDecimal unitPrice) {}
