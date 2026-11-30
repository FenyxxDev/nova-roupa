package br.com.novaroupa.dto;

/** Endereço retornado pelo ViaCEP enriquecido com estimativa de frete. */
public record CepEnderecoDTO(
        String cep,
        String logradouro,
        String bairro,
        String localidade,
        String uf,
        Double freteEstimado,
        Integer prazoDiasUteis
) {}
