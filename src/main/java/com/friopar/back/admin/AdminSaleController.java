package com.friopar.back.admin;

import com.friopar.back.checkout.CheckoutItemRequest;
import com.friopar.back.order.Order;
import com.friopar.back.order.OrderDto;
import com.friopar.back.order.OrderItem;
import com.friopar.back.order.OrderMapper;
import com.friopar.back.order.OrderRepository;
import com.friopar.back.order.OrderStatus;
import com.friopar.back.notification.AdminNotificationService;
import com.friopar.back.notification.AdminNotificationType;
import com.friopar.back.product.ProductStockService;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Registers a sale made outside the site's own checkout (WhatsApp, in person) so it's reflected
 * in stock and order history. Created directly as PAID — there's no payment gateway involved.
 */
@RestController
@RequestMapping("/api/admin/sales")
public class AdminSaleController {

    private final ProductStockService stockService;
    private final OrderRepository orderRepository;
    private final OrderMapper mapper;
    private final AdminNotificationService adminNotificationService;

    public AdminSaleController(ProductStockService stockService, OrderRepository orderRepository, OrderMapper mapper,
                                AdminNotificationService adminNotificationService) {
        this.stockService = stockService;
        this.orderRepository = orderRepository;
        this.mapper = mapper;
        this.adminNotificationService = adminNotificationService;
    }

    @PostMapping
    public OrderDto create(@RequestBody AdminSaleRequest request) {
        List<CheckoutItemRequest> catalogItems = request.catalogItems() != null ? request.catalogItems() : List.of();
        List<CustomSaleItemRequest> customItems = request.customItems() != null ? request.customItems() : List.of();
        if (catalogItems.isEmpty() && customItems.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Adicione pelo menos um item à venda.");
        }
        for (CustomSaleItemRequest custom : customItems) {
            if (custom.description() == null || custom.description().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Descrição do item avulso é obrigatória.");
            }
            if (custom.quantity() < 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantidade inválida.");
            }
            if (custom.unitPrice() == null || custom.unitPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Preço inválido.");
            }
        }

        String customerName = request.customerName() == null || request.customerName().isBlank()
            ? "Venda avulsa" : request.customerName().trim();
        Order order = new Order(customerName, null, null, "manual");
        if (request.customerDocument() != null && !request.customerDocument().isBlank()) {
            order.setCustomerDocument(request.customerDocument());
        }
        BigDecimal total = BigDecimal.ZERO;

        for (ProductStockService.ReservedItem item : stockService.reserve(catalogItems)) {
            order.getItems().add(new OrderItem(order, item.productId(), item.productName(), item.quantity(), item.unitPrice()));
            total = total.add(item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())));
        }
        for (CustomSaleItemRequest custom : customItems) {
            String productId = "CUSTOM-" + UUID.randomUUID();
            order.getItems().add(new OrderItem(order, productId, custom.description(), custom.quantity(), custom.unitPrice()));
            total = total.add(custom.unitPrice().multiply(BigDecimal.valueOf(custom.quantity())));
        }

        order.setStatus(OrderStatus.PAID);
        order.setTotal(total);
        orderRepository.save(order);
        adminNotificationService.notify(AdminNotificationType.NEW_SALE,
            "Nova venda avulsa registrada: " + order.getId() + " — R$ " + total, order.getId());
        return mapper.toDto(order);
    }
}
