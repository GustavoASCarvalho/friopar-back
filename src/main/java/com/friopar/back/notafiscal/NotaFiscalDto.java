package com.friopar.back.notafiscal;

import java.time.Instant;

public record NotaFiscalDto(
    String id,
    String orderId,
    int numero,
    int serie,
    String chaveAcesso,
    String protocolo,
    String status,
    String motivoRejeicao,
    boolean xmlDisponivel,
    Instant createdAt
) {
    public static NotaFiscalDto from(NotaFiscal nota) {
        return new NotaFiscalDto(
            nota.getId(),
            nota.getOrderId(),
            nota.getNumero(),
            nota.getSerie(),
            nota.getChaveAcesso(),
            nota.getProtocolo(),
            nota.getStatus().name(),
            nota.getMotivoRejeicao(),
            nota.getXmlAutorizado() != null,
            nota.getCreatedAt()
        );
    }
}
