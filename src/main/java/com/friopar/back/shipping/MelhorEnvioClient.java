package com.friopar.back.shipping;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class MelhorEnvioClient {

    private static final Logger log = LoggerFactory.getLogger(MelhorEnvioClient.class);
    private static final String USER_AGENT = "Vindrise (vendas@vindrise.com.br)";

    private final MelhorEnvioProperties properties;
    private final MelhorEnvioTokenRepository tokenRepository;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public MelhorEnvioClient(MelhorEnvioProperties properties, MelhorEnvioTokenRepository tokenRepository,
                              ObjectMapper objectMapper) {
        this.properties = properties;
        this.tokenRepository = tokenRepository;
        this.objectMapper = objectMapper;
        HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .version(HttpClient.Version.HTTP_1_1)
            .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder().baseUrl(properties.baseUrl()).requestFactory(requestFactory).build();
    }

    public String buildAuthorizeUrl(String state) {
        return properties.baseUrl() + "/oauth/authorize"
            + "?client_id=" + properties.clientId()
            + "&redirect_uri=" + properties.redirectUri()
            + "&response_type=code"
            + "&scope=shipping-calculate"
            + "&state=" + state;
    }

    public void exchangeAuthorizationCode(String code) {
        JsonNode body = restClient.post()
            .uri("/oauth/token")
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of(
                "grant_type", "authorization_code",
                "client_id", properties.clientId(),
                "client_secret", properties.clientSecret(),
                "redirect_uri", properties.redirectUri(),
                "code", code
            ))
            .retrieve()
            .body(JsonNode.class);
        saveTokenResponse(body);
    }

    private void refreshAccessToken(String refreshToken) {
        JsonNode body = restClient.post()
            .uri("/oauth/token")
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of(
                "grant_type", "refresh_token",
                "client_id", properties.clientId(),
                "client_secret", properties.clientSecret(),
                "refresh_token", refreshToken
            ))
            .retrieve()
            .body(JsonNode.class);
        saveTokenResponse(body);
    }

    private void saveTokenResponse(JsonNode body) {
        String accessToken = body.get("access_token").asText();
        String refreshToken = body.get("refresh_token").asText();
        long expiresInSeconds = body.get("expires_in").asLong();
        Instant expiresAt = Instant.now().plusSeconds(expiresInSeconds);

        MelhorEnvioToken token = tokenRepository.findById(MelhorEnvioToken.SINGLETON_ID)
            .orElseGet(() -> new MelhorEnvioToken(accessToken, refreshToken, expiresAt));
        token.apply(accessToken, refreshToken, expiresAt);
        tokenRepository.save(token);
    }

    private String currentAccessToken() {
        MelhorEnvioToken token = tokenRepository.findById(MelhorEnvioToken.SINGLETON_ID)
            .orElseThrow(() -> new MelhorEnvioNotConnectedException());
        if (token.getExpiresAt() == null || token.getExpiresAt().isBefore(Instant.now().plusSeconds(3600))) {
            log.info("Token do Melhor Envio perto de expirar ou expirado — renovando.");
            refreshAccessToken(token.getRefreshToken());
            return tokenRepository.findById(MelhorEnvioToken.SINGLETON_ID)
                .orElseThrow(() -> new MelhorEnvioNotConnectedException())
                .getAccessToken();
        }
        return token.getAccessToken();
    }

    public List<MelhorEnvioQuoteOption> calculate(String originCep, String destinationCep, List<MelhorEnvioProductItem> products) {
        String accessToken = currentAccessToken();

        List<Map<String, Object>> productItems = products.stream()
            .map(item -> {
                Map<String, Object> map = new java.util.LinkedHashMap<>();
                map.put("id", item.productId());
                map.put("width", item.widthCm());
                map.put("height", item.heightCm());
                map.put("length", item.lengthCm());
                map.put("weight", item.weightKg());
                map.put("insurance_value", item.insuranceValue());
                map.put("quantity", item.quantity());
                return map;
            })
            .toList();

        Map<String, Object> request = Map.of(
            "from", Map.of("postal_code", originCep),
            "to", Map.of("postal_code", destinationCep),
            "products", productItems
        );

        JsonNode response = restClient.post()
            .uri("/api/v2/me/shipment/calculate")
            .header("Authorization", "Bearer " + accessToken)
            .header("User-Agent", USER_AGENT)
            .accept(MediaType.APPLICATION_JSON)
            .contentType(MediaType.APPLICATION_JSON)
            .body(request)
            .retrieve()
            .body(JsonNode.class);

        return parseQuoteResponse(response);
    }

    private List<MelhorEnvioQuoteOption> parseQuoteResponse(JsonNode response) {
        List<MelhorEnvioQuoteOption> options = new java.util.ArrayList<>();
        if (response == null || !response.isArray()) {
            return options;
        }
        for (JsonNode node : response) {
            if (node.has("error")) {
                continue;
            }
            String id = node.path("id").asText(null);
            String priceText = node.path("custom_price").asText(null);
            if (id == null || priceText == null) {
                continue;
            }
            BigDecimal price = new BigDecimal(priceText);
            String name = node.path("name").asText("");
            Integer deliveryDays = node.path("custom_delivery_time").isMissingNode() ? null : node.path("custom_delivery_time").asInt();
            String carrierName = node.path("company").path("name").asText("");
            options.add(new MelhorEnvioQuoteOption(id, name, carrierName, price, deliveryDays));
        }
        return options;
    }

    public static class MelhorEnvioNotConnectedException extends RuntimeException {
        public MelhorEnvioNotConnectedException() {
            super("Frete ainda não configurado — conecte a conta do Melhor Envio.");
        }
    }
}
