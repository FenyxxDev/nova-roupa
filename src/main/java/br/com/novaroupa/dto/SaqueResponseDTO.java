package br.com.novaroupa.dto;

import br.com.novaroupa.model.SaqueVendedor;
import br.com.novaroupa.model.StatusSaque;

import java.time.LocalDateTime;

public record SaqueResponseDTO(
        Long id,
        String vendedor,
        Double valor,
        String chavePix,
        StatusSaque status,
        String comprovanteRef,
        String observacao,
        LocalDateTime dataSolicitacao,
        LocalDateTime dataProcessamento
) {
    public static SaqueResponseDTO de(SaqueVendedor s) {
        return new SaqueResponseDTO(
                s.getId(),
                s.getVendedor().getUsername(),
                s.getValor(),
                s.getChavePix(),
                s.getStatus(),
                s.getComprovanteRef(),
                s.getObservacao(),
                s.getDataSolicitacao(),
                s.getDataProcessamento()
        );
    }
}
