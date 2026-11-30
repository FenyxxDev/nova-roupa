package br.com.novaroupa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RedefinirSenhaRequestDTO(
        @NotBlank @Size(max = 200) String token,
        @NotBlank @Size(min = 6, max = 100) String novaSenha
) {}
