package com.friopar.back.shipping;

import java.math.BigDecimal;

public record MelhorEnvioQuoteOption(String serviceId, String serviceName, String carrierName, BigDecimal price, Integer deliveryDays) {}
