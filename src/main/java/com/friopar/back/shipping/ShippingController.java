package com.friopar.back.shipping;

import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/shipping")
public class ShippingController {

    private final ShippingService shippingService;
    private final MelhorEnvioClient melhorEnvioClient;

    public ShippingController(ShippingService shippingService, MelhorEnvioClient melhorEnvioClient) {
        this.shippingService = shippingService;
        this.melhorEnvioClient = melhorEnvioClient;
    }

    @PostMapping("/quote")
    public List<ShippingOptionDto> quote(@RequestBody ShippingQuoteRequest request) {
        return shippingService.quote(request.cep(), request.items());
    }

    @GetMapping("/melhor-envio/callback")
    public ResponseEntity<String> callback(@RequestParam("code") String code) {
        melhorEnvioClient.exchangeAuthorizationCode(code);
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML)
            .body("<p>Conta do Melhor Envio conectada com sucesso. Pode fechar esta aba.</p>");
    }
}
