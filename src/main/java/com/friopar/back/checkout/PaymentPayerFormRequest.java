package com.friopar.back.checkout;

public record PaymentPayerFormRequest(String email, PaymentIdentificationFormRequest identification) {}
