package com.friopar.back.admin;

import com.friopar.back.checkout.CheckoutService;
import com.friopar.back.notafiscal.NotaFiscal;
import com.friopar.back.notafiscal.NotaFiscalRepository;
import com.friopar.back.order.Order;
import com.friopar.back.order.OrderDto;
import com.friopar.back.order.OrderMapper;
import com.friopar.back.order.OrderRepository;
import com.friopar.back.order.OrderStatus;
import com.friopar.back.product.ProductStockService;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final OrderRepository orderRepository;
    private final OrderMapper mapper;
    private final ProductStockService stockService;
    private final CheckoutService checkoutService;
    private final NotaFiscalRepository notaFiscalRepository;

    public AdminOrderController(OrderRepository orderRepository, OrderMapper mapper, ProductStockService stockService,
                                 CheckoutService checkoutService, NotaFiscalRepository notaFiscalRepository) {
        this.orderRepository = orderRepository;
        this.mapper = mapper;
        this.stockService = stockService;
        this.checkoutService = checkoutService;
        this.notaFiscalRepository = notaFiscalRepository;
    }

    @GetMapping
    public List<AdminOrderListItemDto> list() {
        List<Order> orders = orderRepository.findAllByOrderByCreatedAtDesc();
        List<String> orderIds = orders.stream().map(Order::getId).toList();

        // findByOrderIdInOrderByCreatedAtDesc já volta ordenado do mais novo pro mais velho, então
        // o primeiro valor que cada orderId encontra ao popular o map é a nota mais recente dele.
        Map<String, NotaFiscal> latestByOrderId = notaFiscalRepository.findByOrderIdInOrderByCreatedAtDesc(orderIds).stream()
            .collect(Collectors.toMap(NotaFiscal::getOrderId, Function.identity(), (first, ignoredDuplicate) -> first));

        return orders.stream()
            .map(order -> {
                NotaFiscal nota = latestByOrderId.get(order.getId());
                return new AdminOrderListItemDto(mapper.toDto(order),
                    nota != null ? nota.getStatus().name() : null,
                    nota != null ? nota.getMotivoRejeicao() : null,
                    nota != null ? nota.getNumero() : null,
                    nota != null ? nota.getSerie() : null);
            })
            .toList();
    }

    @PutMapping("/{id}")
    public OrderDto update(@PathVariable String id, @RequestBody AdminOrderUpdateRequest request) {
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado."));

        OrderStatus status;
        try {
            status = OrderStatus.valueOf(request.status());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status inválido.");
        }

        OrderStatus previousStatus = order.getStatus();
        order.setStatus(status);
        order.setTrackingCode(request.trackingCode() == null || request.trackingCode().isBlank() ? null : request.trackingCode().trim());
        orderRepository.save(order);

        if (status == OrderStatus.CANCELED && previousStatus != OrderStatus.CANCELED) {
            stockService.restore(order.getItems());
        }

        return mapper.toDto(order);
    }

    @PostMapping("/{id}/check-payment")
    public OrderDto checkPayment(@PathVariable String id) {
        return mapper.toDto(checkoutService.checkPayment(id));
    }
}
