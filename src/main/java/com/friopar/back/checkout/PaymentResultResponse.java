package com.friopar.back.checkout;

public record PaymentResultResponse(
    String orderId,
    String status,
    String statusDetail,
    String qrCode,
    String qrCodeBase64,
    String ticketUrl
) {}
