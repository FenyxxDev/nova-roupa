package br.com.novaroupa.controller;

import br.com.novaroupa.dto.CarteiraResumoDTO;
import br.com.novaroupa.dto.SaqueRequestDTO;
import br.com.novaroupa.dto.SaqueResponseDTO;
import br.com.novaroupa.service.CarteiraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Endpoints financeiros da carteira do vendedor (saldo, chave Pix e saques). */
@RestController
@RequestMapping("/api/carteira")
@PreAuthorize("hasAnyRole('VENDEDOR', 'ADMIN')")
public class CarteiraController {

    private final CarteiraService service;

    public CarteiraController(CarteiraService service) {
        this.service = service;
    }

    @GetMapping("/resumo")
    public CarteiraResumoDTO resumo(Authentication auth) {
        return service.obterResumo(auth.getName());
    }

    @PutMapping("/chave-pix")
    public Map<String, String> atualizarChavePix(@RequestBody Map<String, String> body, Authentication auth) {
        return service.atualizarChavePix(auth.getName(), body.get("chavePix"));
    }

    @PostMapping("/sacar")
    public ResponseEntity<SaqueResponseDTO> sacar(@Valid @RequestBody SaqueRequestDTO dados, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.solicitarSaque(auth.getName(), dados));
    }
}
