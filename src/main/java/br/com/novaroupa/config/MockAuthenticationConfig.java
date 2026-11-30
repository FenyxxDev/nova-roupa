package br.com.novaroupa.config;

import br.com.novaroupa.model.Usuario;
import br.com.novaroupa.repository.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

import java.util.Optional;

/** Identidades para desenvolvimento local e autenticação mista (banco de dados + demos); nunca habilitadas no profile ldap. */
@Configuration
@Profile("!ldap")
public class MockAuthenticationConfig {

    @Bean
    UserDetailsService userDetailsService(PasswordEncoder passwordEncoder, UsuarioRepository usuarioRepository) {
        InMemoryUserDetailsManager inMemory = new InMemoryUserDetailsManager(
                User.withUsername("admin").password(passwordEncoder.encode("admin-demo-123"))
                        .roles("ADMIN").build(),
                User.withUsername("vendedor").password(passwordEncoder.encode("vendedor-demo-123"))
                        .roles("VENDEDOR").build(),
                User.withUsername("comprador").password(passwordEncoder.encode("comprador-demo-123"))
                        .roles("COMPRADOR").build()
        );

        return username -> {
            Optional<Usuario> doBanco = usuarioRepository.findByUsername(username);
            if (doBanco.isPresent() && doBanco.get().getSenha() != null && !doBanco.get().getSenha().isBlank()) {
                Usuario u = doBanco.get();
                return User.withUsername(u.getUsername())
                        .password(u.getSenha())
                        .roles(u.getTipoPerfil().name())
                        .disabled(!u.isAtivo())
                        .build();
            }
            return inMemory.loadUserByUsername(username);
        };
    }
}
