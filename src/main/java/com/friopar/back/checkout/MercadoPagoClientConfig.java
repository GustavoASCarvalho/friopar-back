package com.friopar.back.checkout;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class MercadoPagoClientConfig {

    private static final Logger log = LoggerFactory.getLogger(MercadoPagoClientConfig.class);

    private final MercadoPagoProperties properties;

    public MercadoPagoClientConfig(MercadoPagoProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void init() {
        if (!properties.hasAccessToken()) {
            log.warn("MP_ACCESS_TOKEN não configurado — checkout com Mercado Pago vai falhar até isso ser definido.");
            return;
        }
        com.mercadopago.MercadoPagoConfig.setAccessToken(properties.accessToken());
    }
}
