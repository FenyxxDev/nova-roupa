package br.com.novaroupa.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

/** Registro de transação financeira vinculada a uma proposta aceita. */
@Entity
@Table(name = "pagamentos", indexes = {
        @Index(name = "idx_pagamentos_proposta", columnList = "proposta_id"),
        @Index(name = "idx_pagamentos_id_externo", columnList = "id_externo"),
        @Index(name = "uk_pagamentos_idempotencia", columnList = "chave_idempotencia", unique = true)
})
public class Pagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposta_id", nullable = false)
    private PropostaNegociacao proposta;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pagador_id", nullable = false)
    private Usuario pagador;

    @NotBlank
    @Column(nullable = false, length = 40)
    private String gateway;

    @Column(name = "id_externo", length = 120)
    private String idExterno;

    @NotBlank
    @Column(name = "chave_idempotencia", nullable = false, length = 100, unique = true)
    private String chaveIdempotencia;

    @NotNull
    @Positive
    @Column(name = "valor_total", nullable = false)
    private Double valorTotal;

    @Column(name = "taxa_plataforma_percentual")
    private Double taxaPlataformaPercentual = 8.0;

    @Column(name = "valor_taxa_plataforma")
    private Double valorTaxaPlataforma = 0.0;

    @Column(name = "valor_liquido_vendedor")
    private Double valorLiquidoVendedor = 0.0;

    @Column(name = "repassado_vendedor")
    private Boolean repassadoVendedor = false;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusPagamento status = StatusPagamento.PENDENTE;

    @Column(name = "qr_code_copia_cola", columnDefinition = "TEXT")
    private String qrCodeCopiaCola;

    @Column(name = "qr_code_base64", columnDefinition = "TEXT")
    private String qrCodeBase64;

    @Column(name = "ticket_url", length = 500)
    private String ticketUrl;

    @NotNull
    @Column(name = "data_criacao", nullable = false, updatable = false)
    private LocalDateTime dataCriacao;

    @NotNull
    @Column(name = "data_atualizacao", nullable = false)
    private LocalDateTime dataAtualizacao;

    @Column(name = "data_expiracao")
    private LocalDateTime dataExpiracao;

    protected Pagamento() {
    }

    public Pagamento(PropostaNegociacao proposta, Usuario pagador, String gateway,
                     String chaveIdempotencia, Double valorTotal) {
        this.proposta = proposta;
        this.pagador = pagador;
        this.gateway = gateway;
        this.chaveIdempotencia = chaveIdempotencia;
        this.valorTotal = valorTotal;
        this.status = StatusPagamento.PENDENTE;
    }

    @PrePersist
    void inicializar() {
        LocalDateTime agora = LocalDateTime.now();
        if (status == null) status = StatusPagamento.PENDENTE;
        if (dataCriacao == null) dataCriacao = agora;
        if (dataAtualizacao == null) dataAtualizacao = agora;
        if (dataExpiracao == null) dataExpiracao = agora.plusMinutes(30);
    }

    @PreUpdate
    void atualizar() {
        dataAtualizacao = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public PropostaNegociacao getProposta() { return proposta; }
    public Usuario getPagador() { return pagador; }
    public String getGateway() { return gateway; }
    public void setGateway(String gateway) { this.gateway = gateway; }
    public String getIdExterno() { return idExterno; }
    public void setIdExterno(String idExterno) { this.idExterno = idExterno; }
    public String getChaveIdempotencia() { return chaveIdempotencia; }
    public Double getValorTotal() { return valorTotal; }
    public StatusPagamento getStatus() { return status; }
    public void setStatus(StatusPagamento status) { this.status = status; }
    public String getQrCodeCopiaCola() { return qrCodeCopiaCola; }
    public void setQrCodeCopiaCola(String qrCodeCopiaCola) { this.qrCodeCopiaCola = qrCodeCopiaCola; }
    public String getQrCodeBase64() { return qrCodeBase64; }
    public void setQrCodeBase64(String qrCodeBase64) { this.qrCodeBase64 = qrCodeBase64; }
    public String getTicketUrl() { return ticketUrl; }
    public void setTicketUrl(String ticketUrl) { this.ticketUrl = ticketUrl; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public LocalDateTime getDataAtualizacao() { return dataAtualizacao; }
    public LocalDateTime getDataExpiracao() { return dataExpiracao; }
    public void setDataExpiracao(LocalDateTime dataExpiracao) { this.dataExpiracao = dataExpiracao; }
    public Double getTaxaPlataformaPercentual() { return taxaPlataformaPercentual != null ? taxaPlataformaPercentual : 8.0; }
    public void setTaxaPlataformaPercentual(Double taxa) { this.taxaPlataformaPercentual = taxa; }
    public Double getValorTaxaPlataforma() { return valorTaxaPlataforma != null ? valorTaxaPlataforma : 0.0; }
    public void setValorTaxaPlataforma(Double valor) { this.valorTaxaPlataforma = valor; }
    public Double getValorLiquidoVendedor() { return valorLiquidoVendedor != null ? valorLiquidoVendedor : 0.0; }
    public void setValorLiquidoVendedor(Double valor) { this.valorLiquidoVendedor = valor; }
    public boolean isRepassadoVendedor() { return Boolean.TRUE.equals(repassadoVendedor); }
    public void setRepassadoVendedor(boolean repassado) { this.repassadoVendedor = repassado; }
}
