package br.com.novaroupa.dto;

import java.util.List;

/** Extrato consolidado da carteira financeira do vendedor com split de comissão e saques. */
public record CarteiraResumoDTO(
        Double saldoDisponivel,
        Double totalBrutoVendido,
        Double totalTaxasPlataforma,
        Double totalLiquidoGanho,
        Double totalSacado,
        Double totalEmProcessamento,
        String chavePix,
        Double taxaPlataformaPercentual,
        List<SaqueResponseDTO> saques,
        List<PagamentoResponseDTO> recebimentos
) {}
