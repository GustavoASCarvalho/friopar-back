package com.friopar.back.googleauth;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "google")
public record GoogleAuthProperties(String clientId) {}
