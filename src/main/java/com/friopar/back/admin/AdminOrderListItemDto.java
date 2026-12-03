package com.friopar.back.admin;

import com.friopar.back.order.OrderDto;

public record AdminOrderListItemDto(
    OrderDto order,
    String notaFiscalStatus,
    String notaFiscalMotivoRejeicao,
    Integer notaFiscalNumero,
    Integer notaFiscalSerie
) {}
