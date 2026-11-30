package br.com.novaroupa.dto;

import br.com.novaroupa.model.LoteRetalho;
import br.com.novaroupa.model.StatusLote;
import br.com.novaroupa.model.TipoTecido;

import java.time.LocalDateTime;

/** Dados públicos retornados após a criação de um lote. */
public record LoteResponseDTO(
        Long id,
        String vendedor,
        TipoTecido tipoTecido,
        Double pesoKg,
        Double metragemAproximada,
        Double precoBaseKg,
        String corPredominante,
        String descricao,
        String fotosUrls,
        String localizacao,
        StatusLote status,
        LocalDateTime dataPublicacao
) {
    public static LoteResponseDTO de(LoteRetalho lote) {
        return new LoteResponseDTO(
                lote.getId(),
                lote.getVendedor().getUsername(),
                lote.getTipoTecido(),
                lote.getPesoKg(),
                lote.getMetragemAproximada(),
                lote.getPrecoBaseKg(),
                lote.getCorPredominante(),
                lote.getDescricao(),
                lote.getFotosUrls(),
                lote.getLocalizacao(),
                lote.getStatus(),
                lote.getDataPublicacao()
        );
    }
}
