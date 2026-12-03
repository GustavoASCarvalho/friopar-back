package com.friopar.back.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record SiteProperties(String siteBaseUrl, String apiBaseUrl) {}
