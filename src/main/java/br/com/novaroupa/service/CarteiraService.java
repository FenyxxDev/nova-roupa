package br.com.novaroupa.service;

import br.com.novaroupa.dto.CarteiraResumoDTO;
import br.com.novaroupa.dto.PagamentoResponseDTO;
import br.com.novaroupa.dto.SaqueRequestDTO;
import br.com.novaroupa.dto.SaqueResponseDTO;
import br.com.novaroupa.model.Pagamento;
import br.com.novaroupa.model.SaqueVendedor;
import br.com.novaroupa.model.StatusPagamento;
import br.com.novaroupa.model.StatusSaque;
import br.com.novaroupa.model.Usuario;
import br.com.novaroupa.repository.PagamentoRepository;
import br.com.novaroupa.repository.SaqueVendedorRepository;
import br.com.novaroupa.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Gerencia saldo do vendedor, chave Pix, solicitações de saque e conciliação administrativa. */
@Service
public class CarteiraService {

    private final UsuarioRepository usuarioRepository;
    private final PagamentoRepository pagamentoRepository;
    private final SaqueVendedorRepository saqueRepository;
    private final NotificacaoRealtimeService notificacoes;
    private final double taxaPlataformaPercentual;

    public CarteiraService(
            UsuarioRepository usuarioRepository,
            PagamentoRepository pagamentoRepository,
            SaqueVendedorRepository saqueRepository,
            NotificacaoRealtimeService notificacoes,
            @Value("${app.pagamento.taxa-plataforma-percentual:8.0}") double taxaPlataformaPercentual) {
        this.usuarioRepository = usuarioRepository;
        this.pagamentoRepository = pagamentoRepository;
        this.saqueRepository = saqueRepository;
        this.notificacoes = notificacoes;
        this.taxaPlataformaPercentual = taxaPlataformaPercentual;
    }

    @Transactional(readOnly = true)
    public CarteiraResumoDTO obterResumo(String username) {
        Usuario vendedor = buscarUsuario(username);
        List<Pagamento> recebimentos = pagamentoRepository.findRecebimentosDoVendedor(vendedor, StatusPagamento.APROVADO);
        List<SaqueVendedor> saques = saqueRepository.findByVendedorOrderByDataSolicitacaoDesc(vendedor);

        double totalBruto = recebimentos.stream().mapToDouble(Pagamento::getValorTotal).sum();
        double totalTaxas = recebimentos.stream().mapToDouble(Pagamento::getValorTaxaPlataforma).sum();
        double totalLiquido = recebimentos.stream().mapToDouble(Pagamento::getValorLiquidoVendedor).sum();
        double totalSacado = saqueRepository.sumValorByVendedorAndStatusIn(vendedor, Set.of(StatusSaque.CONCLUIDO));
        double emProcessamento = saqueRepository.sumValorByVendedorAndStatusIn(
                vendedor, Set.of(StatusSaque.SOLICITADO, StatusSaque.PROCESSANDO));

        return new CarteiraResumoDTO(
                arredondar(vendedor.getSaldoDisponivel()),
                arredondar(totalBruto),
                arredondar(totalTaxas),
                arredondar(totalLiquido),
                arredondar(totalSacado),
                arredondar(emProcessamento),
                vendedor.getChavePix(),
                taxaPlataformaPercentual,
                saques.stream().map(SaqueResponseDTO::de).toList(),
                recebimentos.stream().map(PagamentoResponseDTO::de).toList()
        );
    }

    @Transactional
    public Map<String, String> atualizarChavePix(String username, String chavePix) {
        if (!StringUtils.hasText(chavePix) || chavePix.trim().length() < 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe uma chave Pix válida (CPF, CNPJ, E-mail, Telefone ou Chave Aleatória)");
        }
        Usuario vendedor = buscarUsuario(username);
        vendedor.setChavePix(chavePix.trim());
        usuarioRepository.save(vendedor);
        return Map.of("chavePix", vendedor.getChavePix());
    }

    @Transactional
    public SaqueResponseDTO solicitarSaque(String username, SaqueRequestDTO dados) {
        Usuario vendedor = buscarUsuario(username);
        String chavePix = StringUtils.hasText(dados.chavePix()) ? dados.chavePix().trim() : vendedor.getChavePix();
        if (!StringUtils.hasText(chavePix)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cadastre uma chave Pix antes de solicitar o saque");
        }

        double valorSolicitado = arredondar(dados.valor());
        if (valorSolicitado < 10.0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O valor mínimo de saque é R$ 10,00");
        }
        if (vendedor.getSaldoDisponivel() < valorSolicitado) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    String.format(Locale.forLanguageTag("pt-BR"),
                            "Saldo insuficiente. Disponível: R$ %.2f", vendedor.getSaldoDisponivel()));
        }

        vendedor.setChavePix(chavePix);
        vendedor.setSaldoDisponivel(vendedor.getSaldoDisponivel() - valorSolicitado);
        usuarioRepository.save(vendedor);

        SaqueVendedor saque = saqueRepository.save(new SaqueVendedor(vendedor, valorSolicitado, chavePix));
        notificacoes.publicar(vendedor.getUsername(), "saque-solicitado",
                String.format(Locale.forLanguageTag("pt-BR"),
                        "Solicitação de saque Pix de R$ %.2f registrada para a chave %s.",
                        valorSolicitado, chavePix),
                Map.of("saqueId", saque.getId(), "valor", valorSolicitado));

        return SaqueResponseDTO.de(saque);
    }

    @Transactional(readOnly = true)
    public List<SaqueResponseDTO> listarTodosSaques() {
        return saqueRepository.findAllByOrderByDataSolicitacaoDesc()
                .stream()
                .map(SaqueResponseDTO::de)
                .toList();
    }

    @Transactional
    public SaqueResponseDTO processarSaqueAdmin(Long saqueId, StatusSaque novoStatus, String observacao) {
        SaqueVendedor saque = saqueRepository.findById(saqueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitação de saque não encontrada"));

        if (saque.getStatus() == StatusSaque.CONCLUIDO || saque.getStatus() == StatusSaque.REJEITADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este saque já foi finalizado");
        }

        saque.setStatus(novoStatus);
        saque.setObservacao(observacao);
        saque.setDataProcessamento(LocalDateTime.now());

        if (novoStatus == StatusSaque.CONCLUIDO) {
            saque.setComprovanteRef("PIX-OUT-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase(Locale.ROOT));
            notificacoes.publicar(saque.getVendedor().getUsername(), "saque-concluido",
                    String.format(Locale.forLanguageTag("pt-BR"),
                            "Repasse Pix de R$ %.2f concluído (Comprovante %s).",
                            saque.getValor(), saque.getComprovanteRef()),
                    Map.of("saqueId", saque.getId(), "comprovante", saque.getComprovanteRef()));
        } else if (novoStatus == StatusSaque.REJEITADO) {
            Usuario vendedor = saque.getVendedor();
            vendedor.setSaldoDisponivel(vendedor.getSaldoDisponivel() + saque.getValor());
            usuarioRepository.save(vendedor);
            notificacoes.publicar(vendedor.getUsername(), "saque-rejeitado",
                    String.format(Locale.forLanguageTag("pt-BR"),
                            "Saque #%d de R$ %.2f estornado para sua carteira. %s",
                            saque.getId(), saque.getValor(), observacao != null ? observacao : ""),
                    Map.of("saqueId", saque.getId()));
        }

        return SaqueResponseDTO.de(saqueRepository.save(saque));
    }

    private Usuario buscarUsuario(String username) {
        return usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));
    }

    private double arredondar(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
