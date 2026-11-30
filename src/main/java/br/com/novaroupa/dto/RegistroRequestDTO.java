package br.com.novaroupa.dto;

import br.com.novaroupa.model.TipoPerfil;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Dados submetidos para o cadastro de uma nova conta no marketplace. */
public record RegistroRequestDTO(
        @NotBlank
        @Size(min = 3, max = 100)
        String username,

        @NotBlank
        @Size(min = 6, max = 100)
        String password,

        @NotBlank
        @Size(max = 150)
        String nomeCompleto,

        @Email
        @Size(max = 254)
        String email,

        @Size(max = 30)
        String telefoneContato,

        @NotNull
        TipoPerfil tipoPerfil
) {
}
