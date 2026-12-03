package com.friopar.back.product;

import com.friopar.back.checkout.CheckoutItemRequest;
import com.friopar.back.order.OrderItem;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductStockService {

    private final ProductRepository productRepository;

    public ProductStockService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public record ReservedItem(String productId, String productName, int quantity, BigDecimal unitPrice) {}

    /**
     * Locks each product row for the duration of this (short) transaction, so two checkouts
     * racing for the same product's last units serialize instead of both reading stale stock
     * and overselling it.
     */
    @Transactional
    public List<ReservedItem> reserve(List<CheckoutItemRequest> items) {
        List<ReservedItem> reserved = new ArrayList<>();
        for (CheckoutItemRequest line : items) {
            if (line.quantity() < 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantidade inválida.");
            }
            Product product = productRepository.findByIdForUpdate(line.productId())
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Produto não encontrado: " + line.productId()));
            if (!product.isInStock()) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT, product.getName() + " está sem estoque no momento.");
            }
            if (product.getStockQuantity() != null && line.quantity() > product.getStockQuantity()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Só temos " + product.getStockQuantity() + " unidade(s) de " + product.getName() + " em estoque.");
            }
            product.decreaseStock(line.quantity());
            reserved.add(new ReservedItem(product.getId(), product.getName(), line.quantity(), product.getPrice()));
        }
        return reserved;
    }

    @Transactional
    public void restore(List<OrderItem> items) {
        for (OrderItem item : items) {
            productRepository.findByIdForUpdate(item.getProductId())
                .ifPresent(product -> product.increaseStock(item.getQuantity()));
        }
    }
}
