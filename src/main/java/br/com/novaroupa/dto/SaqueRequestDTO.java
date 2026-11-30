package br.com.novaroupa.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SaqueRequestDTO(
        @NotNull @DecimalMin(value = "10.00", message = "O valor mínimo para saque é R$ 10,00") Double valor,
        @Size(max = 150) String chavePix
) {}
