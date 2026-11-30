package br.com.novaroupa.dto;

import br.com.novaroupa.model.ModalidadeEntrega;
import br.com.novaroupa.model.PropostaNegociacao;
import br.com.novaroupa.model.StatusPropostaNegociacao;
import java.time.LocalDateTime;

/** Representação segura de uma proposta para consumo da API. */
public record PropostaResponseDTO(Long id, Long loteId, String comprador, String vendedor,
                                  String mensagem, String telefoneContato,
                                  Double valorOfertado, Double quantidadeKg,
                                  StatusPropostaNegociacao status,
                                  LocalDateTime dataCriacao, LocalDateTime dataAtualizacao,
                                  ModalidadeEntrega modalidadeEntrega, String cepEntrega,
                                  String enderecoEntrega, Double valorFrete,
                                  String codigoRastreio) {
    public PropostaResponseDTO(Long id, Long loteId, String comprador, String vendedor,
                               String mensagem, String telefoneContato,
                               Double valorOfertado, Double quantidadeKg,
                               StatusPropostaNegociacao status,
                               LocalDateTime dataCriacao, LocalDateTime dataAtualizacao) {
        this(id, loteId, comprador, vendedor, mensagem, telefoneContato, valorOfertado, quantidadeKg,
                status, dataCriacao, dataAtualizacao, ModalidadeEntrega.RETIRADA_LOCAL, null, null, 0.0, null);
    }

    public static PropostaResponseDTO de(PropostaNegociacao p) {
        return new PropostaResponseDTO(p.getId(), p.getLote().getId(),
                p.getComprador().getUsername(), p.getLote().getVendedor().getUsername(),
                p.getMensagem(), p.getTelefoneContato(), p.getValorOfertado(), p.getQuantidadeKg(),
                p.getStatus(),
                p.getDataCriacao(), p.getDataAtualizacao(),
                p.getModalidadeEntrega(), p.getCepEntrega(), p.getEnderecoEntrega(), p.getValorFrete(),
                p.getCodigoRastreio());
    }
}
