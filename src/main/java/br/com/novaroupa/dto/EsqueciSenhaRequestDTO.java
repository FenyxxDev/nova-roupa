package br.com.novaroupa.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EsqueciSenhaRequestDTO(
        @NotBlank @Size(max = 254) String identificador
) {}
