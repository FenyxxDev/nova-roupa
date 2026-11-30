package br.com.novaroupa.service;

import br.com.novaroupa.dto.MercadoPagoWebhookDTO;
import br.com.novaroupa.dto.PagamentoResponseDTO;
import br.com.novaroupa.model.Pagamento;
import br.com.novaroupa.model.PropostaNegociacao;
import br.com.novaroupa.model.StatusPagamento;
import br.com.novaroupa.model.StatusPropostaNegociacao;
import br.com.novaroupa.model.Usuario;
import br.com.novaroupa.repository.PagamentoRepository;
import br.com.novaroupa.repository.PropostaNegociacaoRepository;
import br.com.novaroupa.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Integração real com a API de Pagamentos Pix do Mercado Pago (/v1/payments),
 * com fallback automático para SANDBOX_PIX quando o token não estiver configurado.
 */
@Service
public class PagamentoMercadoPagoService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PagamentoMercadoPagoService.class);
    private static final String MP_API_BASE = "https://api.mercadopago.com/v1/payments";

    private final PagamentoRepository pagamentoRepository;
    private final PropostaNegociacaoRepository propostaRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacaoRealtimeService notificacoes;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String accessToken;
    private final String notificationUrl;
    private final String webhookSecret;
    private final double taxaPlataformaPercentual;

    public PagamentoMercadoPagoService(
            PagamentoRepository pagamentoRepository,
            PropostaNegociacaoRepository propostaRepository,
            UsuarioRepository usuarioRepository,
            NotificacaoRealtimeService notificacoes,
            ObjectMapper objectMapper,
            @Value("${app.pagamento.mercado-pago.access-token:}") String accessToken,
            @Value("${app.pagamento.mercado-pago.webhook-url:}") String notificationUrl,
            @Value("${app.pagamento.mercado-pago.webhook-secret:}") String webhookSecret,
            @Value("${app.pagamento.taxa-plataforma-percentual:8.0}") double taxaPlataformaPercentual) {
        this.pagamentoRepository = pagamentoRepository;
        this.propostaRepository = propostaRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacoes = notificacoes;
        this.objectMapper = objectMapper;
        this.accessToken = accessToken;
        this.notificationUrl = notificationUrl;
        this.webhookSecret = webhookSecret;
        this.taxaPlataformaPercentual = taxaPlataformaPercentual;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Transactional
    public PagamentoResponseDTO gerarPix(Long propostaId, String username, boolean admin) {
        PropostaNegociacao proposta = propostaRepository.findById(propostaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proposta não encontrada"));

        if (!admin && !proposta.getComprador().getUsername().equals(username)) {
            throw new AccessDeniedException("Somente o comprador da proposta pode gerar o pagamento");
        }

        if (proposta.getStatus() != StatusPropostaNegociacao.ACEITA
                && proposta.getStatus() != StatusPropostaNegociacao.CONCLUIDA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "O pagamento só pode ser gerado para propostas aceitas pelo vendedor");
        }

        var existente = pagamentoRepository.findTopByPropostaIdOrderByDataCriacaoDesc(propostaId);
        if (existente.isPresent()) {
            Pagamento pag = existente.get();
            if (pag.getStatus() == StatusPagamento.APROVADO
                    || (pag.getStatus() == StatusPagamento.PENDENTE
                    && pag.getDataExpiracao() != null
                    && pag.getDataExpiracao().isAfter(LocalDateTime.now()))) {
                return PagamentoResponseDTO.de(pag);
            }
        }

        Usuario pagador = usuarioRepository.findByUsername(proposta.getComprador().getUsername())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pagador não encontrado"));

        double valorTotal = calcularValorTotal(proposta);
        String idempotencyKey = "novaroupa-prop-" + proposta.getId() + "-" + UUID.randomUUID();

        Pagamento pagamento;
        if (StringUtils.hasText(accessToken)) {
            pagamento = criarNoMercadoPago(proposta, pagador, valorTotal, idempotencyKey);
        } else {
            pagamento = criarSandboxPix(proposta, pagador, valorTotal, idempotencyKey);
        }
        aplicarSplitComissao(pagamento);

        return PagamentoResponseDTO.de(pagamentoRepository.save(pagamento));
    }

    @Transactional(readOnly = true)
    public PagamentoResponseDTO consultarPorProposta(Long propostaId, String username, boolean admin) {
        PropostaNegociacao proposta = propostaRepository.findById(propostaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proposta não encontrada"));

        boolean participante = proposta.getComprador().getUsername().equals(username)
                || proposta.getLote().getVendedor().getUsername().equals(username);
        if (!admin && !participante) {
            throw new AccessDeniedException("Acesso restrito aos participantes da negociação");
        }

        Pagamento pagamento = pagamentoRepository.findTopByPropostaIdOrderByDataCriacaoDesc(propostaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Nenhum pagamento gerado para esta proposta"));
        return PagamentoResponseDTO.de(pagamento);
    }

    @Transactional
    public PagamentoResponseDTO confirmarSandbox(Long pagamentoId, String username, boolean admin) {
        Pagamento pagamento = pagamentoRepository.findById(pagamentoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pagamento não encontrado"));

        if (!"SANDBOX_PIX".equals(pagamento.getGateway())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A confirmação manual só é permitida para pagamentos em modo SANDBOX_PIX");
        }

        if (!admin && !pagamento.getPagador().getUsername().equals(username)) {
            throw new AccessDeniedException("Somente o pagador ou administrador pode confirmar no modo sandbox");
        }

        if (pagamento.getStatus() == StatusPagamento.APROVADO) {
            return PagamentoResponseDTO.de(pagamento);
        }

        aprovarPagamento(pagamento);
        return PagamentoResponseDTO.de(pagamentoRepository.save(pagamento));
    }

    @Transactional
    public void processarWebhook(MercadoPagoWebhookDTO payload, String xSignature, String xRequestId) {
        if (payload == null || payload.data() == null || !StringUtils.hasText(payload.data().id())) {
            return;
        }
        String paymentId = payload.data().id();
        if (StringUtils.hasText(webhookSecret) && !validarAssinaturaHmac(paymentId, xSignature, xRequestId)) {
            LOGGER.warn("Assinatura HMAC inválida no webhook do Mercado Pago para paymentId={}", paymentId);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Assinatura de webhook inválida");
        }
        LOGGER.info("Webhook Mercado Pago recebido para paymentId={}", paymentId);

        if (!StringUtils.hasText(accessToken)) {
            LOGGER.warn("Webhook ignorado: MERCADO_PAGO_ACCESS_TOKEN não configurado");
            return;
        }

        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(MP_API_BASE + "/" + paymentId))
                    .header("Authorization", "Bearer " + accessToken)
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                LOGGER.warn("Falha ao consultar pagamento {} no Mercado Pago: HTTP {}", paymentId, resp.statusCode());
                return;
            }

            JsonNode node = objectMapper.readTree(resp.body());
            String statusMp = node.path("status").asText("");
            var opt = pagamentoRepository.findByIdExterno(paymentId);
            if (opt.isEmpty()) {
                LOGGER.warn("Pagamento externo {} não encontrado localmente", paymentId);
                return;
            }

            Pagamento pagamento = opt.get();
            switch (statusMp) {
                case "approved" -> aprovarPagamento(pagamento);
                case "rejected" -> pagamento.setStatus(StatusPagamento.REJEITADO);
                case "cancelled" -> pagamento.setStatus(StatusPagamento.CANCELADO);
                default -> pagamento.setStatus(StatusPagamento.PENDENTE);
            }
            pagamentoRepository.save(pagamento);
        } catch (Exception e) {
            LOGGER.error("Erro ao processar webhook do Mercado Pago para paymentId={}", paymentId, e);
        }
    }

    private boolean validarAssinaturaHmac(String dataId, String xSignature, String xRequestId) {
        if (!StringUtils.hasText(xSignature)) return false;
        String ts = null;
        String v1 = null;
        for (String parte : xSignature.split(",")) {
            String[] kv = parte.trim().split("=", 2);
            if (kv.length == 2) {
                if ("ts".equals(kv[0])) ts = kv[1];
                else if ("v1".equals(kv[0])) v1 = kv[1];
            }
        }
        if (!StringUtils.hasText(ts) || !StringUtils.hasText(v1)) return false;
        try {
            String manifest = "id:" + dataId + ";request-id:" + (xRequestId != null ? xRequestId : "") + ";ts:" + ts + ";";
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String esperado = java.util.HexFormat.of().formatHex(mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8)));
            return java.security.MessageDigest.isEqual(
                    esperado.getBytes(StandardCharsets.UTF_8),
                    v1.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }

    private void aplicarSplitComissao(Pagamento pagamento) {
        double percentual = Math.max(0.0, Math.min(50.0, taxaPlataformaPercentual));
        double total = pagamento.getValorTotal();
        double taxa = Math.round(total * (percentual / 100.0) * 100.0) / 100.0;
        double liquido = Math.round((total - taxa) * 100.0) / 100.0;
        pagamento.setTaxaPlataformaPercentual(percentual);
        pagamento.setValorTaxaPlataforma(taxa);
        pagamento.setValorLiquidoVendedor(liquido);
    }

    private void aprovarPagamento(Pagamento pagamento) {
        pagamento.setStatus(StatusPagamento.APROVADO);
        if (pagamento.getValorLiquidoVendedor() <= 0.0) {
            aplicarSplitComissao(pagamento);
        }

        PropostaNegociacao proposta = pagamento.getProposta();
        proposta.setStatus(StatusPropostaNegociacao.CONCLUIDA);
        propostaRepository.save(proposta);

        Usuario vendedor = proposta.getLote().getVendedor();
        if (!pagamento.isRepassadoVendedor()) {
            vendedor.setSaldoDisponivel(vendedor.getSaldoDisponivel() + pagamento.getValorLiquidoVendedor());
            usuarioRepository.save(vendedor);
            pagamento.setRepassadoVendedor(true);
        }

        Map<String, Object> dados = new HashMap<>();
        dados.put("pagamentoId", pagamento.getId());
        dados.put("propostaId", proposta.getId());
        dados.put("valorTotal", pagamento.getValorTotal());
        dados.put("valorLiquidoVendedor", pagamento.getValorLiquidoVendedor());
        dados.put("valorTaxaPlataforma", pagamento.getValorTaxaPlataforma());

        notificacoes.publicar(proposta.getComprador().getUsername(), "pagamento-aprovado",
                String.format(Locale.forLanguageTag("pt-BR"),
                        "Pagamento Pix de R$ %.2f aprovado. Negociação #%d concluída.",
                        pagamento.getValorTotal(), proposta.getId()),
                dados);

        notificacoes.publicar(vendedor.getUsername(), "pagamento-aprovado",
                String.format(Locale.forLanguageTag("pt-BR"),
                        "Crédito de R$ %.2f liberado na sua Carteira (Proposta #%d, taxa de %.1f%% aplicada).",
                        pagamento.getValorLiquidoVendedor(), proposta.getId(), pagamento.getTaxaPlataformaPercentual()),
                dados);
    }

    private Pagamento criarNoMercadoPago(PropostaNegociacao proposta, Usuario pagador,
                                         double valorTotal, String idempotencyKey) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("transaction_amount", Math.round(valorTotal * 100.0) / 100.0);
            body.put("description", "Nova Roupa - Proposta #" + proposta.getId() + " (Lote #" + proposta.getLote().getId() + ")");
            body.put("payment_method_id", "pix");
            body.put("external_reference", "proposta-" + proposta.getId());
            if (StringUtils.hasText(notificationUrl)) {
                body.put("notification_url", notificationUrl);
            }
            Map<String, Object> payer = new HashMap<>();
            String emailPagador = pagador.getEmail();
            if (!StringUtils.hasText(emailPagador) || emailPagador.endsWith(".local")) {
                emailPagador = pagador.getUsername().replaceAll("[^a-zA-Z0-9._-]", "") + "@novaroupa.com.br";
            }
            payer.put("email", emailPagador);
            payer.put("first_name", pagador.getNomeCompleto());
            body.put("payer", payer);

            String json = objectMapper.writeValueAsString(body);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(MP_API_BASE))
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Content-Type", "application/json")
                    .header("X-Idempotency-Key", idempotencyKey)
                    .timeout(Duration.ofSeconds(15))
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                LOGGER.error("Erro na API Mercado Pago (HTTP {}): {}", response.statusCode(), response.body());
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Não foi possível gerar o Pix no Mercado Pago. Verifique as credenciais.");
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode txData = root.path("point_of_interaction").path("transaction_data");

            Pagamento pag = new Pagamento(proposta, pagador, "MERCADO_PAGO", idempotencyKey, valorTotal);
            pag.setIdExterno(root.path("id").asText());
            pag.setQrCodeCopiaCola(txData.path("qr_code").asText());
            String base64 = txData.path("qr_code_base64").asText("");
            pag.setQrCodeBase64(StringUtils.hasText(base64) ? "data:image/png;base64," + base64 : null);
            pag.setTicketUrl(txData.path("ticket_url").asText(null));
            pag.setDataExpiracao(LocalDateTime.now().plusMinutes(30));
            return pag;
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            LOGGER.error("Falha de comunicação com Mercado Pago", e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Erro ao comunicar com o gateway de pagamento");
        }
    }

    private Pagamento criarSandboxPix(PropostaNegociacao proposta, Usuario pagador,
                                      double valorTotal, String idempotencyKey) {
        String idExterno = "SANDBOX-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(Locale.ROOT);
        String valorFmt = String.format(Locale.US, "%.2f", valorTotal);
        String txId = "NR" + proposta.getId() + "SBOX";
        String copiaCola = gerarEmvPixSandbox(valorFmt, txId);
        String svgQr = gerarSvgQrCodeSandbox(valorFmt, proposta.getId(), idExterno);

        Pagamento pag = new Pagamento(proposta, pagador, "SANDBOX_PIX", idempotencyKey, valorTotal);
        pag.setIdExterno(idExterno);
        pag.setQrCodeCopiaCola(copiaCola);
        pag.setQrCodeBase64("data:image/svg+xml;base64," + Base64.getEncoder().encodeToString(svgQr.getBytes(StandardCharsets.UTF_8)));
        pag.setDataExpiracao(LocalDateTime.now().plusMinutes(30));
        return pag;
    }

    private double calcularValorTotal(PropostaNegociacao proposta) {
        double valorKg = proposta.getValorOfertado() != null ? proposta.getValorOfertado() : 0.0;
        double qtdKg = proposta.getQuantidadeKg() != null ? proposta.getQuantidadeKg() : 1.0;
        double frete = proposta.getValorFrete() != null ? proposta.getValorFrete() : 0.0;
        double total = (valorKg * qtdKg) + frete;
        return Math.max(0.01, Math.round(total * 100.0) / 100.0);
    }

    private String gerarEmvPixSandbox(String valor, String txId) {
        String base = "00020126580014br.gov.bcb.pix0136novaroupa-sandbox@marketplace.local520400005303986"
                + "54" + String.format("%02d", valor.length()) + valor
                + "5802BR5910NOVA ROUPA6006RECIFE62" + String.format("%02d", txId.length() + 4)
                + "05" + String.format("%02d", txId.length()) + txId + "6304";
        return base + calcularCrc16(base);
    }

    private String calcularCrc16(String payload) {
        int crc = 0xFFFF;
        for (byte b : payload.getBytes(StandardCharsets.UTF_8)) {
            crc ^= (b & 0xFF) << 8;
            for (int i = 0; i < 8; i++) {
                crc = (crc & 0x8000) != 0 ? (crc << 1) ^ 0x1021 : crc << 1;
            }
        }
        return String.format("%04X", crc & 0xFFFF);
    }

    private String gerarSvgQrCodeSandbox(String valor, Long propostaId, String ref) {
        return """
                <svg xmlns="http://www.w3.org/2000/svg" width="240" height="240" viewBox="0 0 240 240">
                  <rect width="240" height="240" fill="#ffffff" rx="12"/>
                  <rect x="16" y="16" width="56" height="56" fill="none" stroke="#0f766e" stroke-width="8"/>
                  <rect x="30" y="30" width="28" height="28" fill="#0f766e"/>
                  <rect x="168" y="16" width="56" height="56" fill="none" stroke="#0f766e" stroke-width="8"/>
                  <rect x="182" y="30" width="28" height="28" fill="#0f766e"/>
                  <rect x="16" y="168" width="56" height="56" fill="none" stroke="#0f766e" stroke-width="8"/>
                  <rect x="30" y="182" width="28" height="28" fill="#0f766e"/>
                  <rect x="88" y="24" width="16" height="16" fill="#0f172a"/>
                  <rect x="120" y="24" width="16" height="32" fill="#0f172a"/>
                  <rect x="88" y="56" width="32" height="16" fill="#0f172a"/>
                  <rect x="24" y="96" width="32" height="16" fill="#0f172a"/>
                  <rect x="72" y="88" width="96" height="64" rx="8" fill="#f0fdfa" stroke="#0f766e" stroke-width="2"/>
                  <text x="120" y="114" text-anchor="middle" font-family="Arial,sans-serif" font-size="14" font-weight="bold" fill="#0f766e">PIX SANDBOX</text>
                  <text x="120" y="136" text-anchor="middle" font-family="Arial,sans-serif" font-size="15" font-weight="bold" fill="#0f172a">R$ %s</text>
                  <rect x="184" y="96" width="24" height="24" fill="#0f172a"/>
                  <rect x="184" y="136" width="16" height="16" fill="#0f172a"/>
                  <rect x="96" y="168" width="24" height="16" fill="#0f172a"/>
                  <rect x="136" y="168" width="48" height="16" fill="#0f172a"/>
                  <rect x="96" y="200" width="64" height="16" fill="#0f172a"/>
                  <rect x="176" y="200" width="32" height="16" fill="#0f766e"/>
                  <text x="120" y="232" text-anchor="middle" font-family="monospace" font-size="9" fill="#64748b">PROP #%d · %s</text>
                </svg>
                """.formatted(valor, propostaId, ref);
    }
}
