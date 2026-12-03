package com.friopar.back.order;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderRepository orderRepository;
    private final OrderMapper mapper;

    public OrderController(OrderRepository orderRepository, OrderMapper mapper) {
        this.orderRepository = orderRepository;
        this.mapper = mapper;
    }

    @GetMapping
    public List<OrderDto> myOrders() {
        String email = CurrentCustomer.get();
        if (email == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Faça login pra continuar.");
        }
        return orderRepository.findByCustomerEmailOrderByCreatedAtDesc(email).stream().map(mapper::toDto).toList();
    }
}
