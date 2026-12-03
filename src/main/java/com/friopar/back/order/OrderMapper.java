package com.friopar.back.order;

import com.friopar.back.product.Product;
import com.friopar.back.product.ProductRepository;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper {

    private final ProductRepository productRepository;

    public OrderMapper(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public OrderDto toDto(Order order) {
        List<String> productIds = order.getItems().stream().map(OrderItem::getProductId).toList();
        Map<String, String> imageUrlByProductId = productRepository.findAllById(productIds).stream()
            .collect(Collectors.toMap(Product::getId, product -> product.getImageUrl() == null ? "" : product.getImageUrl()));

        return new OrderDto(
            order.getId(),
            order.getCustomerName(),
            order.getCustomerEmail(),
            order.getCustomerPhone(),
            order.getCustomerDocument(),
            order.getStatus().name(),
            order.getPaymentMethod(),
            order.getTotal(),
            order.getTrackingCode(),
            order.getInvoiceNumber(),
            order.getShippingCep(),
            order.getShippingStreet(),
            order.getShippingNumber(),
            order.getShippingComplement(),
            order.getShippingNeighborhood(),
            order.getShippingCity(),
            order.getShippingState(),
            order.getShippingCost(),
            order.getShippingCarrier(),
            order.getShippingServiceName(),
            order.getShippingDeliveryDays(),
            order.getCreatedAt(),
            order.getUpdatedAt(),
            order.getItems().stream()
                .map(item -> new OrderItemDto(item.getProductId(), item.getProductName(), item.getQuantity(),
                    item.getUnitPrice(), blankToNull(imageUrlByProductId.get(item.getProductId()))))
                .toList()
        );
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
