package com.friopar.back.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderDto(
    String id,
    String customerName,
    String customerEmail,
    String customerPhone,
    String customerDocument,
    String status,
    String paymentMethod,
    BigDecimal total,
    String trackingCode,
    String invoiceNumber,
    String shippingCep,
    String shippingStreet,
    String shippingNumber,
    String shippingComplement,
    String shippingNeighborhood,
    String shippingCity,
    String shippingState,
    BigDecimal shippingCost,
    String shippingCarrier,
    String shippingServiceName,
    Integer shippingDeliveryDays,
    Instant createdAt,
    Instant updatedAt,
    List<OrderItemDto> items
) {}
