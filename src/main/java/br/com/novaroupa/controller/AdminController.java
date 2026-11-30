package br.com.novaroupa.controller;

import br.com.novaroupa.dto.AdminResumoDTO;
import br.com.novaroupa.dto.LoteResponseDTO;
import br.com.novaroupa.dto.PagamentoResponseDTO;
import br.com.novaroupa.dto.SaqueResponseDTO;
import br.com.novaroupa.dto.UsuarioDTO;
import br.com.novaroupa.model.StatusSaque;
import br.com.novaroupa.service.AdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Endpoints do Backoffice Administrativo (exclusivo ROLE_ADMIN). */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService service;

    public AdminController(AdminService service) {
        this.service = service;
    }

    @GetMapping("/resumo")
    public AdminResumoDTO resumo() {
        return service.obterResumo();
    }

    @GetMapping("/usuarios")
    public List<UsuarioDTO> usuarios() {
        return service.listarUsuarios();
    }

    @PatchMapping("/usuarios/{id}/status")
    public UsuarioDTO alterarStatusUsuario(@PathVariable Long id,
                                           @RequestBody Map<String, Boolean> body,
                                           Authentication auth) {
        boolean ativo = Boolean.TRUE.equals(body.get("ativo"));
        return service.alterarStatusUsuario(id, ativo, auth.getName());
    }

    @GetMapping("/lotes")
    public List<LoteResponseDTO> lotes() {
        return service.listarLotes();
    }

    @PatchMapping("/lotes/{id}/moderar")
    public LoteResponseDTO moderarLote(@PathVariable Long id) {
        return service.moderarEncerrarLote(id);
    }

    @GetMapping("/pagamentos")
    public List<PagamentoResponseDTO> pagamentos() {
        return service.listarPagamentos();
    }

    @GetMapping("/saques")
    public List<SaqueResponseDTO> saques() {
        return service.listarSaques();
    }

    @PatchMapping("/saques/{id}/status")
    public SaqueResponseDTO processarSaque(@PathVariable Long id, @RequestBody Map<String, String> body) {
        StatusSaque status = StatusSaque.valueOf(body.getOrDefault("status", "CONCLUIDO"));
        String observacao = body.get("observacao");
        return service.processarSaque(id, status, observacao);
    }
}
