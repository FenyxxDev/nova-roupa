package br.com.novaroupa.controller;

import br.com.novaroupa.dto.EsqueciSenhaRequestDTO;
import br.com.novaroupa.dto.LoginRequestDTO;
import br.com.novaroupa.dto.LoginResponseDTO;
import br.com.novaroupa.dto.RedefinirSenhaRequestDTO;
import br.com.novaroupa.dto.RegistroRequestDTO;
import br.com.novaroupa.model.Usuario;
import br.com.novaroupa.security.LoginRateLimiter;
import br.com.novaroupa.security.JwtTokenProvider;
import br.com.novaroupa.service.RecuperacaoSenhaService;
import br.com.novaroupa.service.UsuarioService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.List;

/** Endpoints de autenticação e registro. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final UsuarioService usuarioService;
    private final LoginRateLimiter loginRateLimiter;
    private final PasswordEncoder passwordEncoder;
    private final RecuperacaoSenhaService recuperacaoSenhaService;

    public AuthController(AuthenticationManager authenticationManager,
                          JwtTokenProvider tokenProvider,
                          UsuarioService usuarioService,
                          LoginRateLimiter loginRateLimiter,
                          PasswordEncoder passwordEncoder,
                          RecuperacaoSenhaService recuperacaoSenhaService) {
        this.authenticationManager = authenticationManager;
        this.tokenProvider = tokenProvider;
        this.usuarioService = usuarioService;
        this.loginRateLimiter = loginRateLimiter;
        this.passwordEncoder = passwordEncoder;
        this.recuperacaoSenhaService = recuperacaoSenhaService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequestDTO request,
                                   HttpServletRequest httpRequest) {
        LoginRateLimiter.Decision decision = loginRateLimiter.tryAcquire(httpRequest.getRemoteAddr());
        if (!decision.allowed()) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("Retry-After", Long.toString(decision.retryAfterSeconds()))
                    .body(Map.of("message", "Muitas tentativas de login. Tente novamente mais tarde."));
        }
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
            usuarioService.garantirPerfilLocal(authentication.getName(), authentication.getAuthorities());
            List<String> roles = authentication.getAuthorities().stream()
                    .map(authority -> authority.getAuthority())
                    .toList();
            return ResponseEntity.ok(new LoginResponseDTO(tokenProvider.generateToken(authentication), "Bearer",
                    authentication.getName(), roles, tokenProvider.getExpirationMs()));
        } catch (AuthenticationException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Credenciais inválidas"));
        }
    }

    @PostMapping("/registro")
    public ResponseEntity<?> registro(@Valid @RequestBody RegistroRequestDTO request,
                                      HttpServletRequest httpRequest) {
        LoginRateLimiter.Decision decision = loginRateLimiter.tryAcquire(httpRequest.getRemoteAddr());
        if (!decision.allowed()) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("Retry-After", Long.toString(decision.retryAfterSeconds()))
                    .body(Map.of("message", "Muitas solicitações. Tente novamente em instantes."));
        }
        Usuario usuario = usuarioService.registrar(request, passwordEncoder);
        String papel = "ROLE_" + usuario.getTipoPerfil().name();
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                usuario.getUsername(),
                null,
                List.of(new SimpleGrantedAuthority(papel))
        );
        String token = tokenProvider.generateToken(authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new LoginResponseDTO(
                token,
                "Bearer",
                usuario.getUsername(),
                List.of(papel),
                tokenProvider.getExpirationMs()
        ));
    }

    @PostMapping("/esqueci-senha")
    public ResponseEntity<Map<String, String>> esqueciSenha(@Valid @RequestBody EsqueciSenhaRequestDTO request,
                                                            HttpServletRequest httpRequest) {
        LoginRateLimiter.Decision decision = loginRateLimiter.tryAcquire(httpRequest.getRemoteAddr());
        if (!decision.allowed()) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("Retry-After", Long.toString(decision.retryAfterSeconds()))
                    .body(Map.of("message", "Muitas solicitações. Tente novamente mais tarde."));
        }
        recuperacaoSenhaService.solicitarRecuperacao(request.identificador());
        return ResponseEntity.ok(Map.of(
                "message", "Se o usuário ou e-mail existir, enviamos as instruções de recuperação para a caixa de entrada."
        ));
    }

    @PostMapping("/redefinir-senha")
    public ResponseEntity<Map<String, String>> redefinirSenha(@Valid @RequestBody RedefinirSenhaRequestDTO request) {
        recuperacaoSenhaService.redefinirSenha(request.token(), request.novaSenha());
        return ResponseEntity.ok(Map.of(
                "message", "Senha redefinida com sucesso! Você já pode fazer login."
        ));
    }
}
