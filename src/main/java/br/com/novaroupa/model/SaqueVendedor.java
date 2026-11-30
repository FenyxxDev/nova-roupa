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
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

/** Solicitação de saque via Pix feita por um vendedor sobre seu saldo líquido acumulado. */
@Entity
@Table(name = "saques_vendedor", indexes = {
        @Index(name = "idx_saques_vendedor_data", columnList = "vendedor_id, data_solicitacao")
})
public class SaqueVendedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vendedor_id", nullable = false)
    private Usuario vendedor;

    @NotNull
    @Positive
    @Column(nullable = false)
    private Double valor;

    @NotBlank
    @Column(name = "chave_pix", nullable = false, length = 150)
    private String chavePix;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusSaque status = StatusSaque.SOLICITADO;

    @Column(name = "comprovante_ref", length = 120)
    private String comprovanteRef;

    @Column(length = 300)
    private String observacao;

    @NotNull
    @Column(name = "data_solicitacao", nullable = false, updatable = false)
    private LocalDateTime dataSolicitacao;

    @Column(name = "data_processamento")
    private LocalDateTime dataProcessamento;

    protected SaqueVendedor() {
    }

    public SaqueVendedor(Usuario vendedor, Double valor, String chavePix) {
        this.vendedor = vendedor;
        this.valor = valor;
        this.chavePix = chavePix;
        this.status = StatusSaque.SOLICITADO;
    }

    @PrePersist
    void inicializar() {
        if (status == null) status = StatusSaque.SOLICITADO;
        if (dataSolicitacao == null) dataSolicitacao = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Usuario getVendedor() { return vendedor; }
    public Double getValor() { return valor; }
    public String getChavePix() { return chavePix; }
    public StatusSaque getStatus() { return status; }
    public void setStatus(StatusSaque status) { this.status = status; }
    public String getComprovanteRef() { return comprovanteRef; }
    public void setComprovanteRef(String comprovanteRef) { this.comprovanteRef = comprovanteRef; }
    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = observacao; }
    public LocalDateTime getDataSolicitacao() { return dataSolicitacao; }
    public LocalDateTime getDataProcessamento() { return dataProcessamento; }
    public void setDataProcessamento(LocalDateTime dataProcessamento) { this.dataProcessamento = dataProcessamento; }
}
