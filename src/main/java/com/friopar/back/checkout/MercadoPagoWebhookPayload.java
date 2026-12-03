package com.friopar.back.checkout;

public record MercadoPagoWebhookPayload(String type, String action, Data data) {
    public record Data(String id) {}
}
