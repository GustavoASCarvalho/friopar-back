package com.friopar.back.shipping;

import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/shipping")
public class AdminShippingController {

    private final MelhorEnvioClient melhorEnvioClient;

    public AdminShippingController(MelhorEnvioClient melhorEnvioClient) {
        this.melhorEnvioClient = melhorEnvioClient;
    }

    @PostMapping("/melhor-envio/connect")
    public Map<String, String> connect() {
        String state = UUID.randomUUID().toString();
        return Map.of("authorizeUrl", melhorEnvioClient.buildAuthorizeUrl(state));
    }
}
