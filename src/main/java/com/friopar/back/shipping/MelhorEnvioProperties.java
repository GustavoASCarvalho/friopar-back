package com.friopar.back.shipping;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "melhorenvio")
public record MelhorEnvioProperties(String clientId, String clientSecret, String redirectUri, boolean sandbox, String originCep) {

    public String baseUrl() {
        return sandbox ? "https://sandbox.melhorenvio.com.br" : "https://melhorenvio.com.br";
    }
}
