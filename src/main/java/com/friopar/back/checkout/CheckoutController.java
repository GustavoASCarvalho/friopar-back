package com.friopar.back.checkout;

import com.friopar.back.order.OrderDto;
import com.friopar.back.order.OrderMapper;
import com.friopar.back.order.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/checkout")
public class CheckoutController {

    private final CheckoutService checkoutService;
    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final MercadoPagoProperties mercadoPagoProperties;

    public CheckoutController(CheckoutService checkoutService, OrderRepository orderRepository, OrderMapper orderMapper,
                               MercadoPagoProperties mercadoPagoProperties) {
        this.checkoutService = checkoutService;
        this.orderRepository = orderRepository;
        this.orderMapper = orderMapper;
        this.mercadoPagoProperties = mercadoPagoProperties;
    }

    @GetMapping("/config")
    public CheckoutConfigResponse getConfig() {
        return new CheckoutConfigResponse(mercadoPagoProperties.publicKey());
    }

    @PostMapping("/payment")
    public PaymentResultResponse createPayment(@RequestBody CreateCheckoutRequest request) {
        return checkoutService.createPayment(request);
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(
        @RequestHeader(value = "x-signature", required = false) String xSignature,
        @RequestHeader(value = "x-request-id", required = false) String xRequestId,
        @RequestBody MercadoPagoWebhookPayload payload
    ) {
        checkoutService.handleWebhook(xSignature, xRequestId, payload);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/orders/{id}")
    public OrderDto getOrder(@PathVariable String id) {
        return orderRepository.findById(id)
            .map(orderMapper::toDto)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado."));
    }
}
