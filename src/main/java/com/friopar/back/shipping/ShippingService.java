package com.friopar.back.shipping;

import com.friopar.back.checkout.CheckoutItemRequest;
import com.friopar.back.integration.IntegrationLogService;
import com.friopar.back.integration.IntegrationProvider;
import com.friopar.back.product.Product;
import com.friopar.back.product.ProductRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ShippingService {

    private final ProductRepository productRepository;
    private final MelhorEnvioClient melhorEnvioClient;
    private final MelhorEnvioProperties properties;
    private final IntegrationLogService integrationLogService;

    public ShippingService(ProductRepository productRepository, MelhorEnvioClient melhorEnvioClient,
                            MelhorEnvioProperties properties, IntegrationLogService integrationLogService) {
        this.productRepository = productRepository;
        this.melhorEnvioClient = melhorEnvioClient;
        this.properties = properties;
        this.integrationLogService = integrationLogService;
    }

    public List<ShippingOptionDto> quote(String cep, List<CheckoutItemRequest> items) {
        String destinationCep = normalizeCep(cep);
        if (destinationCep.length() != 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CEP inválido.");
        }
        if (items == null || items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O carrinho está vazio.");
        }

        List<MelhorEnvioProductItem> products = items.stream()
            .map(line -> {
                Product product = productRepository.findById(line.productId())
                    .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Produto não encontrado: " + line.productId()));
                return new MelhorEnvioProductItem(
                    product.getId(), product.getWidthCm(), product.getHeightCm(), product.getLengthCm(),
                    product.getWeightKg(), product.getPrice(), line.quantity()
                );
            })
            .toList();

        List<MelhorEnvioQuoteOption> options;
        try {
            options = melhorEnvioClient.calculate(normalizeCep(properties.originCep()), destinationCep, products);
            integrationLogService.record(IntegrationProvider.MELHOR_ENVIO, "calculate_shipping", null, true, null,
                options.size() + " opção(ões) encontrada(s) para " + destinationCep);
        } catch (MelhorEnvioClient.MelhorEnvioNotConnectedException e) {
            integrationLogService.record(IntegrationProvider.MELHOR_ENVIO, "calculate_shipping", null, false, null, e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
        } catch (Exception e) {
            integrationLogService.record(IntegrationProvider.MELHOR_ENVIO, "calculate_shipping", null, false, null, e.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Não foi possível calcular o frete agora. Tente novamente.");
        }

        return options.stream()
            .map(o -> new ShippingOptionDto(o.serviceId(), o.serviceName(), o.carrierName(), o.price(), o.deliveryDays()))
            .toList();
    }

    static String normalizeCep(String cep) {
        return cep == null ? "" : cep.replaceAll("\\D", "");
    }
}
