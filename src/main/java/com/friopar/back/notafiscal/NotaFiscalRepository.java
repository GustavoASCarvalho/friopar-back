package com.friopar.back.notafiscal;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotaFiscalRepository extends JpaRepository<NotaFiscal, String> {
    List<NotaFiscal> findByOrderIdOrderByCreatedAtDesc(String orderId);

    List<NotaFiscal> findByOrderIdInOrderByCreatedAtDesc(List<String> orderIds);

    Optional<NotaFiscal> findFirstByOrderIdAndStatusOrderByCreatedAtDesc(String orderId, NotaFiscalStatus status);
}
