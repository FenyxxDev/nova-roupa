package br.com.novaroupa.service;

import br.com.novaroupa.dto.AdminResumoDTO;
import br.com.novaroupa.dto.LoteResponseDTO;
import br.com.novaroupa.dto.PagamentoResponseDTO;
import br.com.novaroupa.dto.SaqueResponseDTO;
import br.com.novaroupa.dto.UsuarioDTO;
import br.com.novaroupa.model.LoteRetalho;
import br.com.novaroupa.model.StatusLote;
import br.com.novaroupa.model.StatusPagamento;
import br.com.novaroupa.model.StatusSaque;
import br.com.novaroupa.model.Usuario;
import br.com.novaroupa.repository.LoteRetalhoRepository;
import br.com.novaroupa.repository.PagamentoRepository;
import br.com.novaroupa.repository.PropostaNegociacaoRepository;
import br.com.novaroupa.repository.SaqueVendedorRepository;
import br.com.novaroupa.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Regras de moderação, conciliação financeira e auditoria exclusivas do perfil ADMIN. */
@Service
public class AdminService {

    private final UsuarioRepository usuarioRepository;
    private final LoteRetalhoRepository loteRepository;
    private final PropostaNegociacaoRepository propostaRepository;
    private final PagamentoRepository pagamentoRepository;
    private final SaqueVendedorRepository saqueRepository;
    private final CarteiraService carteiraService;
    private final double taxaPlataformaPercentual;

    public AdminService(UsuarioRepository usuarioRepository,
                        LoteRetalhoRepository loteRepository,
                        PropostaNegociacaoRepository propostaRepository,
                        PagamentoRepository pagamentoRepository,
                        SaqueVendedorRepository saqueRepository,
                        CarteiraService carteiraService,
                        @Value("${app.pagamento.taxa-plataforma-percentual:8.0}") double taxaPlataformaPercentual) {
        this.usuarioRepository = usuarioRepository;
        this.loteRepository = loteRepository;
        this.propostaRepository = propostaRepository;
        this.pagamentoRepository = pagamentoRepository;
        this.saqueRepository = saqueRepository;
        this.carteiraService = carteiraService;
        this.taxaPlataformaPercentual = taxaPlataformaPercentual;
    }

    @Transactional(readOnly = true)
    public AdminResumoDTO obterResumo() {
        List<Usuario> todosUsuarios = usuarioRepository.findAll();
        long usuariosAtivos = todosUsuarios.stream().filter(Usuario::isAtivo).count();
        List<LoteRetalho> todosLotes = loteRepository.findAll();
        long lotesDisponiveis = todosLotes.stream()
                .filter(l -> l.getStatus() == StatusLote.DISPONIVEL).count();

        return new AdminResumoDTO(
                todosUsuarios.size(),
                usuariosAtivos,
                todosLotes.size(),
                lotesDisponiveis,
                propostaRepository.count(),
                pagamentoRepository.countByStatus(StatusPagamento.APROVADO),
                pagamentoRepository.countByStatus(StatusPagamento.PENDENTE),
                pagamentoRepository.sumValorTotalByStatus(StatusPagamento.APROVADO),
                pagamentoRepository.sumTaxaPlataformaByStatus(StatusPagamento.APROVADO),
                pagamentoRepository.sumValorLiquidoVendedorByStatus(StatusPagamento.APROVADO),
                saqueRepository.countByStatus(StatusSaque.SOLICITADO),
                taxaPlataformaPercentual
        );
    }

    @Transactional(readOnly = true)
    public List<UsuarioDTO> listarUsuarios() {
        return usuarioRepository.findAll(Sort.by(Sort.Direction.DESC, "dataCadastro"))
                .stream()
                .map(UsuarioDTO::de)
                .toList();
    }

    @Transactional
    public UsuarioDTO alterarStatusUsuario(Long usuarioId, boolean ativo, String adminUsername) {
        Usuario alvo = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));
        if (alvo.getUsername().equals(adminUsername) && !ativo) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "O administrador não pode desativar a própria conta");
        }
        alvo.setAtivo(ativo);
        return UsuarioDTO.de(usuarioRepository.save(alvo));
    }

    @Transactional(readOnly = true)
    public List<LoteResponseDTO> listarLotes() {
        return loteRepository.findAll(Sort.by(Sort.Direction.DESC, "dataPublicacao"))
                .stream()
                .map(LoteResponseDTO::de)
                .toList();
    }

    @Transactional
    public LoteResponseDTO moderarEncerrarLote(Long loteId) {
        LoteRetalho lote = loteRepository.findById(loteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lote não encontrado"));
        lote.setStatus(StatusLote.FINALIZADO);
        return LoteResponseDTO.de(loteRepository.save(lote));
    }

    @Transactional(readOnly = true)
    public List<PagamentoResponseDTO> listarPagamentos() {
        return pagamentoRepository.findAll(Sort.by(Sort.Direction.DESC, "dataCriacao"))
                .stream()
                .map(PagamentoResponseDTO::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SaqueResponseDTO> listarSaques() {
        return carteiraService.listarTodosSaques();
    }

    @Transactional
    public SaqueResponseDTO processarSaque(Long saqueId, StatusSaque status, String observacao) {
        return carteiraService.processarSaqueAdmin(saqueId, status, observacao);
    }
}
