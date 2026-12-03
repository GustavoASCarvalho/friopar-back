package com.friopar.back.notafiscal;

import com.friopar.back.order.Order;
import com.friopar.back.order.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/orders/{id}/nota-fiscal")
public class AdminNotaFiscalController {

    private final OrderRepository orderRepository;
    private final NotaFiscalService notaFiscalService;
    private final NotaFiscalRepository notaFiscalRepository;

    public AdminNotaFiscalController(OrderRepository orderRepository, NotaFiscalService notaFiscalService,
                                      NotaFiscalRepository notaFiscalRepository) {
        this.orderRepository = orderRepository;
        this.notaFiscalService = notaFiscalService;
        this.notaFiscalRepository = notaFiscalRepository;
    }

    @PostMapping
    public NotaFiscalDto emitir(@PathVariable String id) {
        Order order = findOrder(id);
        NotaFiscal nota = notaFiscalService.emitir(order);
        return NotaFiscalDto.from(nota);
    }

    @GetMapping
    public NotaFiscalDto ultima(@PathVariable String id) {
        return notaFiscalRepository.findByOrderIdOrderByCreatedAtDesc(id).stream()
            .findFirst()
            .map(NotaFiscalDto::from)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Nenhuma nota fiscal emitida para esse pedido."));
    }

    @GetMapping("/xml")
    public ResponseEntity<String> xml(@PathVariable String id) {
        NotaFiscal nota = notaFiscalRepository.findFirstByOrderIdAndStatusOrderByCreatedAtDesc(id, NotaFiscalStatus.AUTORIZADA)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Nenhuma nota fiscal autorizada para esse pedido."));
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_XML)
            .header("Content-Disposition", "attachment; filename=\"nfe-" + nota.getChaveAcesso() + ".xml\"")
            .body(nota.getXmlAutorizado());
    }

    private Order findOrder(String id) {
        return orderRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado."));
    }
}
