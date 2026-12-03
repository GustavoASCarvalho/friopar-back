package com.friopar.back.checkout;

import java.util.List;

public record CreateCheckoutRequest(
    List<CheckoutItemRequest> items,
    String customerName,
    String customerEmail,
    String customerPhone,
    String customerDocument,
    String shippingCep,
    String shippingStreet,
    String shippingNumber,
    String shippingComplement,
    String shippingNeighborhood,
    String shippingCity,
    String shippingState,
    String shippingIbgeCode,
    String shippingServiceId,
    PaymentFormRequest paymentFormData
) {}
