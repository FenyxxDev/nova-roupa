package br.com.novaroupa.dto;

import br.com.novaroupa.model.Pagamento;
import br.com.novaroupa.model.StatusPagamento;

import java.time.LocalDateTime;

/** Dados públicos da cobrança Pix retornados ao frontend, incluindo split de comissão. */
public record PagamentoResponseDTO(
        Long id,
        Long propostaId,
        String gateway,
        String idExterno,
        Double valorTotal,
        Double taxaPlataformaPercentual,
        Double valorTaxaPlataforma,
        Double valorLiquidoVendedor,
        StatusPagamento status,
        String qrCodeCopiaCola,
        String qrCodeBase64,
        String ticketUrl,
        LocalDateTime dataCriacao,
        LocalDateTime dataExpiracao
) {
    public static PagamentoResponseDTO de(Pagamento p) {
        return new PagamentoResponseDTO(
                p.getId(),
                p.getProposta().getId(),
                p.getGateway(),
                p.getIdExterno(),
                p.getValorTotal(),
                p.getTaxaPlataformaPercentual(),
                p.getValorTaxaPlataforma(),
                p.getValorLiquidoVendedor(),
                p.getStatus(),
                p.getQrCodeCopiaCola(),
                p.getQrCodeBase64(),
                p.getTicketUrl(),
                p.getDataCriacao(),
                p.getDataExpiracao()
        );
    }
}
