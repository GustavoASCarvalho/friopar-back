package com.friopar.back.shipping;

import java.math.BigDecimal;

public record ShippingOptionDto(String serviceId, String serviceName, String carrierName, BigDecimal price, Integer deliveryDays) {}
