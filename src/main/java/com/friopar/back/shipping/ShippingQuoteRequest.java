package com.friopar.back.shipping;

import com.friopar.back.checkout.CheckoutItemRequest;
import java.util.List;

public record ShippingQuoteRequest(String cep, List<CheckoutItemRequest> items) {}
