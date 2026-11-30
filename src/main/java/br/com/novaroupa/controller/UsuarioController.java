package br.com.novaroupa.controller;

import br.com.novaroupa.dto.PerfilAtualizacaoDTO;
import br.com.novaroupa.dto.UsuarioDTO;
import br.com.novaroupa.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints para consulta e edição do perfil do usuário autenticado. */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public UsuarioDTO meuPerfil(Authentication authentication) {
        return usuarioService.buscarPorUsername(authentication.getName());
    }

    @PutMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public UsuarioDTO atualizarPerfil(@Valid @RequestBody PerfilAtualizacaoDTO dados, Authentication authentication) {
        return usuarioService.atualizarPerfil(authentication.getName(), dados);
    }
}
