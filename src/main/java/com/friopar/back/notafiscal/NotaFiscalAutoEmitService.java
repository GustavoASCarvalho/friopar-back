package com.friopar.back.notafiscal;

import com.friopar.back.notification.AdminNotificationService;
import com.friopar.back.notification.AdminNotificationType;
import com.friopar.back.order.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Fires right after an order transitions to PAID. Runs off the request thread (webhook/checkout
 * callers must never block on — or fail because of — SEFAZ) and never rethrows: a failure here
 * just leaves the order without an authorized nota, visible in the admin list, where the existing
 * manual "Emitir nota" button is still the way to retry after fixing whatever was missing.
 */
@Service
public class NotaFiscalAutoEmitService {

    private static final Logger log = LoggerFactory.getLogger(NotaFiscalAutoEmitService.class);

    private final NotaFiscalService notaFiscalService;
    private final AdminNotificationService adminNotificationService;

    public NotaFiscalAutoEmitService(NotaFiscalService notaFiscalService, AdminNotificationService adminNotificationService) {
        this.notaFiscalService = notaFiscalService;
        this.adminNotificationService = adminNotificationService;
    }

    @Async
    public void tentarEmitirAutomaticamente(Order order) {
        try {
            notaFiscalService.emitir(order);
        } catch (Exception e) {
            log.warn("Emissão automática de nota fiscal falhou para o pedido {} — fica pendente de emissão manual no admin.",
                order.getId(), e);
            adminNotificationService.notify(AdminNotificationType.NFE_AUTO_EMIT_FAILED,
                "Falha ao emitir nota fiscal automaticamente pro pedido " + order.getId() + ": " + e.getMessage(), order.getId());
        }
    }
}
