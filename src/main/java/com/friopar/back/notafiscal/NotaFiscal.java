package com.friopar.back.notafiscal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "nota_fiscal")
public class NotaFiscal {

    public static final String ID_PREFIX = "NF-";

    @Id
    private String id;

    @Column(name = "order_id")
    private String orderId;

    private int numero;

    private int serie;

    @Column(name = "chave_acesso")
    private String chaveAcesso;

    private String protocolo;

    @Enumerated(EnumType.STRING)
    private NotaFiscalStatus status;

    @Column(name = "motivo_rejeicao")
    private String motivoRejeicao;

    @Column(name = "xml_autorizado", columnDefinition = "TEXT")
    private String xmlAutorizado;

    @Column(name = "danfe_disponivel")
    private boolean danfeDisponivel;

    @Column(name = "created_at")
    private Instant createdAt;

    protected NotaFiscal() {}

    public NotaFiscal(String orderId, int numero, int serie) {
        this.id = ID_PREFIX + UUID.randomUUID();
        this.orderId = orderId;
        this.numero = numero;
        this.serie = serie;
        this.status = NotaFiscalStatus.PENDENTE;
        this.createdAt = Instant.now();
    }

    public void marcarAutorizada(String chaveAcesso, String protocolo, String xmlAutorizado) {
        this.status = NotaFiscalStatus.AUTORIZADA;
        this.chaveAcesso = chaveAcesso;
        this.protocolo = protocolo;
        this.xmlAutorizado = xmlAutorizado;
        this.danfeDisponivel = true;
    }

    public void marcarRejeitada(String motivo) {
        this.status = NotaFiscalStatus.REJEITADA;
        this.motivoRejeicao = motivo;
    }

    public String getId() {
        return id;
    }

    public String getOrderId() {
        return orderId;
    }

    public int getNumero() {
        return numero;
    }

    public int getSerie() {
        return serie;
    }

    public String getChaveAcesso() {
        return chaveAcesso;
    }

    public String getProtocolo() {
        return protocolo;
    }

    public NotaFiscalStatus getStatus() {
        return status;
    }

    public String getMotivoRejeicao() {
        return motivoRejeicao;
    }

    public String getXmlAutorizado() {
        return xmlAutorizado;
    }

    public boolean isDanfeDisponivel() {
        return danfeDisponivel;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
