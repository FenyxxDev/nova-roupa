package br.com.novaroupa.service;

import br.com.novaroupa.dto.PerfilAtualizacaoDTO;
import br.com.novaroupa.dto.RegistroRequestDTO;
import br.com.novaroupa.dto.UsuarioDTO;
import br.com.novaroupa.model.TipoPerfil;
import br.com.novaroupa.model.Usuario;
import br.com.novaroupa.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;

/** Garante a existência do perfil local após autenticação e gerencia o registro. */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public Usuario registrar(RegistroRequestDTO dados, PasswordEncoder passwordEncoder) {
        if (dados.tipoPerfil() == TipoPerfil.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Não é permitido registrar conta de administrador pela rota pública");
        }
        if (usuarioRepository.findByUsername(dados.username()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Nome de usuário já está em uso");
        }
        Usuario usuario = new Usuario(dados.username(), dados.tipoPerfil());
        usuario.setNomeCompleto(dados.nomeCompleto());
        usuario.setEmail(dados.email());
        usuario.setTelefoneContato(dados.telefoneContato());
        if (passwordEncoder != null && dados.password() != null) {
            usuario.setSenha(passwordEncoder.encode(dados.password()));
        }
        return usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public UsuarioDTO buscarPorUsername(String username) {
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));
        return UsuarioDTO.de(usuario);
    }

    @Transactional
    public UsuarioDTO atualizarPerfil(String username, PerfilAtualizacaoDTO dados) {
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));
        usuario.setNomeCompleto(dados.nomeCompleto());
        usuario.setEmail(dados.email());
        usuario.setTelefoneContato(dados.telefoneContato());
        return UsuarioDTO.de(usuarioRepository.save(usuario));
    }

    @Transactional
    public Usuario garantirPerfilLocal(String username, Collection<? extends GrantedAuthority> authorities) {
        return usuarioRepository.findByUsername(username)
                .orElseGet(() -> usuarioRepository.save(new Usuario(username, determinarTipoPerfil(authorities))));
    }

    private TipoPerfil determinarTipoPerfil(Collection<? extends GrantedAuthority> authorities) {
        if (possuiPerfil(authorities, "ROLE_ADMIN")) {
            return TipoPerfil.ADMIN;
        }
        if (possuiPerfil(authorities, "ROLE_VENDEDOR")) {
            return TipoPerfil.VENDEDOR;
        }
        return TipoPerfil.COMPRADOR;
    }

    private boolean possuiPerfil(Collection<? extends GrantedAuthority> authorities, String perfil) {
        return authorities != null && authorities.stream()
                .anyMatch(authority -> perfil.equals(authority.getAuthority()));
    }
}
