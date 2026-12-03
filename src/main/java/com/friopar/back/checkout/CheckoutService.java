package com.friopar.back.checkout;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.friopar.back.integration.IntegrationLogService;
import com.friopar.back.integration.IntegrationProvider;
import com.friopar.back.notafiscal.NotaFiscalAutoEmitService;
import com.friopar.back.notification.AdminNotificationService;
import com.friopar.back.notification.AdminNotificationType;
import com.friopar.back.order.Order;
import com.friopar.back.order.OrderItem;
import com.friopar.back.order.OrderRepository;
import com.friopar.back.order.OrderStatus;
import com.friopar.back.product.ProductStockService;
import com.friopar.back.shipping.ShippingOptionDto;
import com.friopar.back.shipping.ShippingService;
import com.mercadopago.client.common.IdentificationRequest;
import com.mercadopago.client.order.OrderClient;
import com.mercadopago.client.order.OrderCreateRequest;
import com.mercadopago.client.order.OrderPayerRequest;
import com.mercadopago.client.order.OrderPaymentMethodRequest;
import com.mercadopago.client.order.OrderPaymentRequest;
import com.mercadopago.client.order.OrderTransactionRequest;
import com.mercadopago.core.MPRequestOptions;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.order.OrderPayment;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CheckoutService {

    private static final Logger log = LoggerFactory.getLogger(CheckoutService.class);

    private final OrderRepository orderRepository;
    private final MercadoPagoProperties mercadoPagoProperties;
    private final MercadoPagoWebhookVerifier webhookVerifier;
    private final ObjectMapper objectMapper;
    private final ShippingService shippingService;
    private final ProductStockService stockService;
    private final IntegrationLogService integrationLogService;
    private final NotaFiscalAutoEmitService notaFiscalAutoEmitService;
    private final AdminNotificationService adminNotificationService;

    public CheckoutService(OrderRepository orderRepository,
                            MercadoPagoProperties mercadoPagoProperties, MercadoPagoWebhookVerifier webhookVerifier,
                            ObjectMapper objectMapper, ShippingService shippingService, ProductStockService stockService,
                            IntegrationLogService integrationLogService, NotaFiscalAutoEmitService notaFiscalAutoEmitService,
                            AdminNotificationService adminNotificationService) {
        this.orderRepository = orderRepository;
        this.mercadoPagoProperties = mercadoPagoProperties;
        this.webhookVerifier = webhookVerifier;
        this.objectMapper = objectMapper;
        this.shippingService = shippingService;
        this.stockService = stockService;
        this.integrationLogService = integrationLogService;
        this.notaFiscalAutoEmitService = notaFiscalAutoEmitService;
        this.adminNotificationService = adminNotificationService;
    }

    public PaymentResultResponse createPayment(CreateCheckoutRequest request) {
        if (isBlank(request.customerName()) || isBlank(request.customerEmail())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nome e e-mail são obrigatórios.");
        }
        if (request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O carrinho está vazio.");
        }
        PaymentFormRequest form = request.paymentFormData();
        if (form == null || isBlank(form.paymentMethodId()) || isBlank(form.paymentTypeId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dados de pagamento ausentes.");
        }
        if (isBlank(request.shippingCep()) || isBlank(request.shippingStreet()) || isBlank(request.shippingNumber())
            || isBlank(request.shippingNeighborhood()) || isBlank(request.shippingCity()) || isBlank(request.shippingState())
            || isBlank(request.shippingServiceId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Endereço de entrega e frete são obrigatórios.");
        }

        Order order = new Order(request.customerName(), request.customerEmail(), request.customerPhone(), null);
        if (!isBlank(request.customerDocument())) {
            order.setCustomerDocument(request.customerDocument());
        }

        // Reserving stock (locking each product row and decrementing its quantity in one short
        // transaction) is what actually prevents overselling: two checkouts racing for the same
        // last unit serialize on the row lock, so only one of them can succeed.
        List<ProductStockService.ReservedItem> reservedItems = stockService.reserve(request.items());
        BigDecimal itemsTotal = BigDecimal.ZERO;
        for (ProductStockService.ReservedItem item : reservedItems) {
            order.getItems().add(new OrderItem(order, item.productId(), item.productName(), item.quantity(), item.unitPrice()));
            itemsTotal = itemsTotal.add(item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())));
        }

        BigDecimal total;
        try {
            // Shipping price always comes from a fresh quote, never from what the client sent —
            // same principle as item prices above, so a tampered price can't be used to pay less
            // than the real cost.
            List<ShippingOptionDto> freshQuote = shippingService.quote(request.shippingCep(), request.items());
            ShippingOptionDto chosenOption = freshQuote.stream()
                .filter(option -> option.serviceId().equals(request.shippingServiceId()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.CONFLICT, "Frete indisponível. Recalcule as opções de entrega e tente novamente."));

            order.setShippingAddress(request.shippingCep(), request.shippingStreet(), request.shippingNumber(),
                request.shippingComplement(), request.shippingNeighborhood(), request.shippingCity(), request.shippingState());
            order.setShippingIbgeCode(request.shippingIbgeCode());
            order.setShippingOption(chosenOption.price(), chosenOption.carrierName(), chosenOption.serviceName(),
                chosenOption.deliveryDays());

            total = itemsTotal.add(chosenOption.price());
        } catch (RuntimeException e) {
            stockService.restore(order.getItems());
            throw e;
        }

        order.setTotal(total);
        orderRepository.save(order);

        String amount = total.setScale(2, RoundingMode.HALF_UP).toPlainString();

        try {
            OrderPayerRequest.OrderPayerRequestBuilder payerBuilder = OrderPayerRequest.builder()
                .email(form.payer() != null && !isBlank(form.payer().email()) ? form.payer().email() : request.customerEmail());
            if (form.payer() != null && form.payer().identification() != null) {
                payerBuilder.identification(IdentificationRequest.builder()
                    .type(form.payer().identification().type())
                    .number(form.payer().identification().number())
                    .build());
            }

            OrderPaymentMethodRequest.OrderPaymentMethodRequestBuilder paymentMethodBuilder = OrderPaymentMethodRequest.builder()
                .id(form.paymentMethodId())
                .type(form.paymentTypeId());
            if (!isBlank(form.token())) {
                paymentMethodBuilder.token(form.token());
            }
            // Installments only apply to card payments — the Orders API rejects the field
            // outright for Pix and other payment types that don't have it.
            if (form.installments() != null) {
                paymentMethodBuilder.installments(form.installments());
            }

            OrderCreateRequest orderCreateRequest = OrderCreateRequest.builder()
                .type("online")
                .processingMode("automatic")
                .totalAmount(amount)
                .externalReference(order.getId())
                .description("Pedido " + order.getId() + " - Vindrise")
                .payer(payerBuilder.build())
                .transactions(OrderTransactionRequest.builder()
                    .payments(List.of(OrderPaymentRequest.builder()
                        .amount(amount)
                        .paymentMethod(paymentMethodBuilder.build())
                        .build()))
                    .build())
                .build();

            MPRequestOptions requestOptions = MPRequestOptions.builder()
                .customHeaders(Map.of("X-Idempotency-Key", order.getId()))
                .build();

            com.mercadopago.resources.order.Order mpOrder = new OrderClient().create(orderCreateRequest, requestOptions);

            integrationLogService.record(IntegrationProvider.MERCADO_PAGO, "create_order", order.getId(), true,
                null, "Pedido criado com status " + mpOrder.getStatus());
            return applyOrderResult(order, mpOrder.getId(), mpOrder.getStatus(), mpOrder.getStatusDetail(),
                firstPayment(mpOrder), form.paymentTypeId());
        } catch (MPApiException e) {
            PaymentResultResponse declined = tryHandleDeclinedOrder(order, e, form.paymentTypeId());
            if (declined != null) {
                integrationLogService.record(IntegrationProvider.MERCADO_PAGO, "create_order", order.getId(), false,
                    e.getApiResponse() != null ? e.getApiResponse().getStatusCode() : null,
                    "Pagamento recusado: " + declined.statusDetail());
                stockService.restore(order.getItems());
                return declined;
            }
            log.error("Falha ao criar pagamento no Mercado Pago para o pedido {}: status={} body={}",
                order.getId(), e.getApiResponse() != null ? e.getApiResponse().getStatusCode() : null,
                e.getApiResponse() != null ? e.getApiResponse().getContent() : null, e);
            integrationLogService.record(IntegrationProvider.MERCADO_PAGO, "create_order", order.getId(), false,
                e.getApiResponse() != null ? e.getApiResponse().getStatusCode() : null, e.getMessage());
            orderRepository.delete(order);
            stockService.restore(order.getItems());
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY, "Não foi possível processar o pagamento agora. Tente novamente em instantes.");
        } catch (MPException e) {
            log.error("Falha ao criar pagamento no Mercado Pago para o pedido {}", order.getId(), e);
            integrationLogService.record(IntegrationProvider.MERCADO_PAGO, "create_order", order.getId(), false,
                null, e.getMessage());
            orderRepository.delete(order);
            stockService.restore(order.getItems());
            throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY, "Não foi possível processar o pagamento agora. Tente novamente em instantes.");
        }
    }

    /**
     * A rejected payment comes back from the Orders API as a non-2xx (402) response rather than a
     * normal body — the order data still rides along inside the error payload, so this parses it
     * out and treats it as a legitimate declined result instead of a system error.
     */
    private PaymentResultResponse tryHandleDeclinedOrder(Order order, MPApiException e, String paymentTypeId) {
        if (e.getApiResponse() == null || e.getApiResponse().getContent() == null) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(e.getApiResponse().getContent());
            JsonNode data = root.get("data");
            if (data == null || data.get("id") == null || data.get("status") == null) {
                return null;
            }
            String mpOrderId = data.get("id").asText();
            String status = data.get("status").asText();
            String statusDetail = data.hasNonNull("status_detail") ? data.get("status_detail").asText() : null;

            JsonNode payments = data.path("transactions").path("payments");
            String paymentStatusDetail = statusDetail;
            String qrCode = null;
            String qrCodeBase64 = null;
            String ticketUrl = null;
            if (payments.isArray() && !payments.isEmpty()) {
                JsonNode payment = payments.get(0);
                if (payment.hasNonNull("status_detail")) {
                    paymentStatusDetail = payment.get("status_detail").asText();
                }
                JsonNode paymentMethod = payment.get("payment_method");
                if (paymentMethod != null) {
                    qrCode = textOrNull(paymentMethod, "qr_code");
                    qrCodeBase64 = textOrNull(paymentMethod, "qr_code_base64");
                    ticketUrl = textOrNull(paymentMethod, "ticket_url");
                }
            }

            order.setMpPaymentId(mpOrderId);
            order.setPaymentMethod(paymentTypeId);
            order.setStatus(mapStatus(status, order.getStatus()));
            orderRepository.save(order);

            return new PaymentResultResponse(order.getId(), status, paymentStatusDetail, qrCode, qrCodeBase64, ticketUrl);
        } catch (Exception parseError) {
            log.warn("Não foi possível interpretar o corpo de erro do Mercado Pago para o pedido {}", order.getId(), parseError);
            return null;
        }
    }

    private PaymentResultResponse applyOrderResult(Order order, String mpOrderId, String status, String statusDetail,
                                                     OrderPayment payment, String paymentTypeId) {
        OrderStatus previousStatus = order.getStatus();
        order.setMpPaymentId(mpOrderId);
        order.setPaymentMethod(paymentTypeId);
        order.setStatus(mapStatus(status, order.getStatus()));
        orderRepository.save(order);
        if (order.getStatus() == OrderStatus.PAID && previousStatus != OrderStatus.PAID) {
            notaFiscalAutoEmitService.tentarEmitirAutomaticamente(order);
            adminNotificationService.notify(AdminNotificationType.NEW_ORDER,
                "Novo pedido pago: " + order.getId() + " — R$ " + order.getTotal(), order.getId());
        }

        String qrCode = null;
        String qrCodeBase64 = null;
        String ticketUrl = null;
        String paymentStatusDetail = statusDetail;
        if (payment != null) {
            if (payment.getStatusDetail() != null) {
                paymentStatusDetail = payment.getStatusDetail();
            }
            if (payment.getPaymentMethod() != null) {
                qrCode = payment.getPaymentMethod().getQrCode();
                qrCodeBase64 = payment.getPaymentMethod().getQrCodeBase64();
                ticketUrl = payment.getPaymentMethod().getTicketUrl();
            }
        }

        return new PaymentResultResponse(order.getId(), status, paymentStatusDetail, qrCode, qrCodeBase64, ticketUrl);
    }

    private OrderPayment firstPayment(com.mercadopago.resources.order.Order mpOrder) {
        if (mpOrder.getTransactions() == null || mpOrder.getTransactions().getPayments() == null
            || mpOrder.getTransactions().getPayments().isEmpty()) {
            return null;
        }
        return mpOrder.getTransactions().getPayments().get(0);
    }

    private String textOrNull(JsonNode node, String field) {
        return node.hasNonNull(field) ? node.get(field).asText() : null;
    }

    public void handleWebhook(String xSignature, String xRequestId, MercadoPagoWebhookPayload payload) {
        if (payload.data() == null || payload.data().id() == null) {
            return;
        }
        String dataId = payload.data().id();

        if (!mercadoPagoProperties.hasWebhookSecret()) {
            log.error("MP_WEBHOOK_SECRET não configurado — recusando processar webhook.");
            integrationLogService.record(IntegrationProvider.MERCADO_PAGO, "webhook", null, false, null,
                "MP_WEBHOOK_SECRET não configurado — webhook recusado.");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Webhook não configurado.");
        }
        boolean valid = webhookVerifier.isValid(xSignature, xRequestId, dataId, mercadoPagoProperties.webhookSecret());
        if (!valid) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Assinatura do webhook inválida.");
        }

        if (!"order".equals(payload.type())) {
            return;
        }

        com.mercadopago.resources.order.Order mpOrder;
        try {
            mpOrder = new OrderClient().get(dataId);
        } catch (MPApiException | MPException e) {
            log.error("Falha ao buscar order {} no Mercado Pago", dataId, e);
            integrationLogService.record(IntegrationProvider.MERCADO_PAGO, "webhook", null, false, null,
                "Falha ao buscar order " + dataId + " no Mercado Pago: " + e.getMessage());
            return;
        }

        String orderId = mpOrder.getExternalReference();
        if (orderId == null) {
            return;
        }

        Order order = orderRepository.findById(orderId).orElse(null);
        if (order == null) {
            log.warn("Webhook do Mercado Pago referencia pedido desconhecido: {}", orderId);
            return;
        }

        applyMpOrderStatus(order, mpOrder, "webhook");
    }

    /**
     * Manual reconciliation for when Mercado Pago's webhook never arrives (e.g. a Pix order stuck
     * PENDING even though it was actually paid) — re-fetches the order from MP and applies the
     * same status mapping the webhook uses.
     */
    public Order checkPayment(String orderId) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado."));
        if (isBlank(order.getMpPaymentId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esse pedido não tem pagamento associado no Mercado Pago.");
        }

        com.mercadopago.resources.order.Order mpOrder;
        try {
            mpOrder = new OrderClient().get(order.getMpPaymentId());
        } catch (MPApiException | MPException e) {
            integrationLogService.record(IntegrationProvider.MERCADO_PAGO, "check_payment", orderId, false, null, e.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Não foi possível consultar o pagamento agora.");
        }

        applyMpOrderStatus(order, mpOrder, "check_payment");
        return order;
    }

    private void applyMpOrderStatus(Order order, com.mercadopago.resources.order.Order mpOrder, String action) {
        OrderStatus previousStatus = order.getStatus();
        OrderStatus newStatus = mapStatus(mpOrder.getStatus(), previousStatus);
        order.setMpPaymentId(mpOrder.getId());
        order.setStatus(newStatus);
        orderRepository.save(order);
        integrationLogService.record(IntegrationProvider.MERCADO_PAGO, action, order.getId(), true, null,
            "Status atualizado para " + newStatus + " (mp status: " + mpOrder.getStatus() + ")");

        if (newStatus == OrderStatus.CANCELED && previousStatus != OrderStatus.CANCELED) {
            stockService.restore(order.getItems());
        }
        if (newStatus == OrderStatus.PAID && previousStatus != OrderStatus.PAID) {
            notaFiscalAutoEmitService.tentarEmitirAutomaticamente(order);
            adminNotificationService.notify(AdminNotificationType.NEW_ORDER,
                "Novo pedido pago: " + order.getId() + " — R$ " + order.getTotal(), order.getId());
        }
    }

    private OrderStatus mapStatus(String mpStatus, OrderStatus current) {
        if (mpStatus == null) {
            return current;
        }
        return switch (mpStatus) {
            case "processed" -> OrderStatus.PAID;
            case "failed", "canceled" -> OrderStatus.CANCELED;
            default -> current;
        };
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
