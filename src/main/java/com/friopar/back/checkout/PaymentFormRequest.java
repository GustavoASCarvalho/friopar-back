package com.friopar.back.checkout;

public record PaymentFormRequest(
    String token,
    String paymentMethodId,
    String paymentTypeId,
    String issuerId,
    Integer installments,
    PaymentPayerFormRequest payer
) {}
