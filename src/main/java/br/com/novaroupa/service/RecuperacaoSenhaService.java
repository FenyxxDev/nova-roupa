package br.com.novaroupa.service;

import br.com.novaroupa.model.TokenRecuperacaoSenha;
import br.com.novaroupa.model.Usuario;
import br.com.novaroupa.repository.TokenRecuperacaoSenhaRepository;
import br.com.novaroupa.repository.UsuarioRepository;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/** Gerencia solicitação de redefinição de senha via token temporário SHA-256 e envio de e-mail HTML. */
@Service
public class RecuperacaoSenhaService {

    private static final Logger LOGGER = LoggerFactory.getLogger(RecuperacaoSenhaService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int EXPIRACAO_MINUTOS = 15;

    private final UsuarioRepository usuarioRepository;
    private final TokenRecuperacaoSenhaRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final String remetente;
    private final String frontendUrl;

    public RecuperacaoSenhaService(
            UsuarioRepository usuarioRepository,
            TokenRecuperacaoSenhaRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            JavaMailSender mailSender,
            @Value("${app.mail.from:no-reply@novaroupa.local}") String remetente,
            @Value("${app.frontend.url:http://localhost:4200}") String frontendUrl) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.remetente = remetente;
        this.frontendUrl = frontendUrl;
    }

    @Transactional
    public void solicitarRecuperacao(String identificador) {
        String limpo = identificador.trim();
        Optional<Usuario> opt = usuarioRepository.findByEmailIgnoreCase(limpo)
                .or(() -> usuarioRepository.findByUsername(limpo));

        if (opt.isEmpty()) {
            LOGGER.debug("Solicitação de recuperação ignorada para identificador inexistente");
            return;
        }

        Usuario usuario = opt.get();
        String tokenBruto = gerarTokenSeguro();
        String hash = sha256Hex(tokenBruto);
        TokenRecuperacaoSenha registro = new TokenRecuperacaoSenha(
                usuario, hash, LocalDateTime.now().plusMinutes(EXPIRACAO_MINUTOS));
        tokenRepository.save(registro);

        enviarEmailRecuperacao(usuario, tokenBruto);
    }

    @Transactional
    public void redefinirSenha(String tokenBruto, String novaSenha) {
        String hash = sha256Hex(tokenBruto.trim());
        TokenRecuperacaoSenha registro = tokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Token de recuperação inválido ou não encontrado"));

        if (registro.isUsado()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Este link de recuperação já foi utilizado");
        }
        if (registro.getExpiraEm().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Este link de recuperação expirou. Solicite um novo.");
        }

        Usuario usuario = registro.getUsuario();
        usuario.setSenha(passwordEncoder.encode(novaSenha));
        usuarioRepository.save(usuario);

        registro.setUsado(true);
        tokenRepository.save(registro);
        LOGGER.info("Senha redefinida com sucesso para o usuário {}", usuario.getUsername());
    }

    private void enviarEmailRecuperacao(Usuario usuario, String tokenBruto) {
        String destinatario = StringUtils.hasText(usuario.getEmail())
                ? usuario.getEmail()
                : usuario.getUsername() + "@novaroupa.local";
        String link = frontendUrl.replaceAll("/$", "") + "/redefinir-senha?token=" + tokenBruto;

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
            helper.setFrom(remetente);
            helper.setTo(destinatario);
            helper.setSubject("Redefinição de senha — Nova Roupa");
            helper.setText("""
                    <div style="font-family:Arial,sans-serif;max-width:560px;margin:0 auto;padding:24px;color:#1e293b;">
                      <h2 style="color:#0f766e;">Nova Roupa — Recuperação de Senha</h2>
                      <p>Olá, <strong>%s</strong>!</p>
                      <p>Recebemos uma solicitação para redefinir a senha da sua conta (<code>%s</code>).</p>
                      <p style="margin:24px 0;">
                        <a href="%s" style="background:#0f766e;color:#ffffff;padding:12px 24px;text-decoration:none;border-radius:6px;font-weight:bold;">
                          Redefinir minha senha
                        </a>
                      </p>
                      <p style="font-size:13px;color:#475569;">
                        Ou copie e cole este token na tela de redefinição:<br/>
                        <code style="background:#f1f5f9;padding:6px 10px;border-radius:4px;display:inline-block;margin-top:6px;">%s</code>
                      </p>
                      <p style="font-size:12px;color:#64748b;">
                        Este link expira em %d minutos. Se você não solicitou esta alteração, ignore este e-mail.
                      </p>
                    </div>
                    """.formatted(usuario.getNomeCompleto(), usuario.getUsername(), link, tokenBruto, EXPIRACAO_MINUTOS), true);
            mailSender.send(mimeMessage);
            LOGGER.info("E-mail de recuperação de senha enviado para {}", destinatario);
        } catch (Exception e) {
            LOGGER.error("Erro ao enviar e-mail de recuperação de senha para {}", destinatario, e);
        }
    }

    private String gerarTokenSeguro() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String valor) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponível", e);
        }
    }
}
