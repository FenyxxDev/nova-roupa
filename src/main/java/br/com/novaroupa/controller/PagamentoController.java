package br.com.novaroupa.controller;

import br.com.novaroupa.dto.MercadoPagoWebhookDTO;
import br.com.novaroupa.dto.PagamentoResponseDTO;
import br.com.novaroupa.service.PagamentoMercadoPagoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Endpoints de checkout Pix (Mercado Pago) e recepção de Webhooks. */
@RestController
@RequestMapping("/api/pagamentos")
public class PagamentoController {

    private final PagamentoMercadoPagoService service;

    public PagamentoController(PagamentoMercadoPagoService service) {
        this.service = service;
    }

    @PostMapping("/proposta/{propostaId}/pix")
    @PreAuthorize("hasAnyRole('COMPRADOR', 'ADMIN')")
    public ResponseEntity<PagamentoResponseDTO> gerarPix(@PathVariable Long propostaId, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.gerarPix(propostaId, auth.getName(), isAdmin(auth)));
    }

    @GetMapping("/proposta/{propostaId}")
    @PreAuthorize("hasAnyRole('COMPRADOR', 'VENDEDOR', 'ADMIN')")
    public PagamentoResponseDTO consultar(@PathVariable Long propostaId, Authentication auth) {
        return service.consultarPorProposta(propostaId, auth.getName(), isAdmin(auth));
    }

    @PostMapping("/{id}/confirmar-sandbox")
    @PreAuthorize("hasAnyRole('COMPRADOR', 'ADMIN')")
    public PagamentoResponseDTO confirmarSandbox(@PathVariable Long id, Authentication auth) {
        return service.confirmarSandbox(id, auth.getName(), isAdmin(auth));
    }

    @PostMapping("/webhook")
    public ResponseEntity<Map<String, String>> webhook(
            @RequestBody MercadoPagoWebhookDTO payload,
            @RequestHeader(value = "x-signature", required = false) String xSignature,
            @RequestHeader(value = "x-request-id", required = false) String xRequestId) {
        service.processarWebhook(payload, xSignature, xRequestId);
        return ResponseEntity.ok(Map.of("status", "received"));
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
