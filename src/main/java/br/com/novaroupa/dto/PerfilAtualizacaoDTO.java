package br.com.novaroupa.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PerfilAtualizacaoDTO(
        @NotBlank
        @Size(max = 150)
        String nomeCompleto,

        @Email
        @Size(max = 254)
        String email,

        @Size(max = 30)
        String telefoneContato
) {
}
