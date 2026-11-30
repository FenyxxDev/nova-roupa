package br.com.novaroupa.config;

import br.com.novaroupa.model.TipoPerfil;
import br.com.novaroupa.model.Usuario;
import br.com.novaroupa.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.util.StringUtils;

import java.util.Optional;

/**
 * Autenticação baseada no banco de dados (BCrypt) com fallback opcional para contas demo
 * APENAS quando {@code app.demo.seed.enabled=true} (desativado por padrão em produção).
 */
@Configuration
@Profile("!ldap")
public class MockAuthenticationConfig {

    @Bean
    UserDetailsService userDetailsService(
            PasswordEncoder passwordEncoder,
            UsuarioRepository usuarioRepository,
            @Value("${app.demo.seed.enabled:true}") boolean demoHabilitado) {

        InMemoryUserDetailsManager inMemory = demoHabilitado
                ? new InMemoryUserDetailsManager(
                        User.withUsername("admin").password(passwordEncoder.encode("admin-demo-123"))
                                .roles("ADMIN").build(),
                        User.withUsername("vendedor").password(passwordEncoder.encode("vendedor-demo-123"))
                                .roles("VENDEDOR").build(),
                        User.withUsername("comprador").password(passwordEncoder.encode("comprador-demo-123"))
                                .roles("COMPRADOR").build())
                : null;

        return username -> {
            Optional<Usuario> doBanco = usuarioRepository.findByUsername(username);
            if (doBanco.isPresent() && StringUtils.hasText(doBanco.get().getSenha())) {
                Usuario u = doBanco.get();
                return User.withUsername(u.getUsername())
                        .password(u.getSenha())
                        .roles(u.getTipoPerfil().name())
                        .disabled(!u.isAtivo())
                        .build();
            }
            if (inMemory != null) {
                return inMemory.loadUserByUsername(username);
            }
            throw new UsernameNotFoundException("Usuário não encontrado: " + username);
        };
    }

    /** Cria ou atualiza a conta ADMIN de produção via variáveis de ambiente seguras. */
    @Bean
    ApplicationRunner adminBootstrap(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.bootstrap-username:}") String adminUser,
            @Value("${app.admin.bootstrap-password:}") String adminPass) {
        return args -> {
            if (!StringUtils.hasText(adminUser) || !StringUtils.hasText(adminPass)) {
                return;
            }
            Usuario admin = usuarioRepository.findByUsername(adminUser.trim())
                    .orElseGet(() -> new Usuario(adminUser.trim(), TipoPerfil.ADMIN));
            admin.setTipoPerfil(TipoPerfil.ADMIN);
            admin.setNomeCompleto("Administrador Nova Roupa");
            admin.setSenha(passwordEncoder.encode(adminPass));
            admin.setAtivo(true);
            usuarioRepository.save(admin);
        };
    }
}
