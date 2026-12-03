package com.friopar.back.notafiscal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Separate bean (not a private method on NotaFiscalService) so the pessimistic lock actually
 * holds for the read-increment-save sequence — a transactional annotation on a method called via
 * {@code this.foo()} from the same class is silently ignored by Spring's proxy, same reasoning as
 * ProductStockService.
 */
@Service
public class NotaFiscalSequenceService {

    private final NotaFiscalSequenceRepository repository;

    public NotaFiscalSequenceService(NotaFiscalSequenceRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public int proximoNumero(int serie) {
        NotaFiscalSequence sequence = repository.findBySerieForUpdate(serie)
            .orElseGet(() -> repository.save(new NotaFiscalSequence(serie, 1)));
        int numero = sequence.consumeNext();
        repository.save(sequence);
        return numero;
    }
}
