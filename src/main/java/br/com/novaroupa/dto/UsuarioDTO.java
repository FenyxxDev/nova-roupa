package br.com.novaroupa.dto;

import br.com.novaroupa.model.TipoPerfil;
import br.com.novaroupa.model.Usuario;

import java.time.LocalDateTime;

public record UsuarioDTO(
        Long id,
        String username,
        String nomeCompleto,
        String email,
        String telefoneContato,
        TipoPerfil tipoPerfil,
        Double reputacaoMedia,
        Integer totalAvaliacoes,
        LocalDateTime dataCadastro,
        boolean ativo
) {
    public static UsuarioDTO de(Usuario u) {
        return new UsuarioDTO(
                u.getId(),
                u.getUsername(),
                u.getNomeCompleto(),
                u.getEmail(),
                u.getTelefoneContato(),
                u.getTipoPerfil(),
                u.getReputacaoMedia(),
                u.getTotalAvaliacoes(),
                u.getDataCadastro(),
                u.isAtivo()
        );
    }
}
