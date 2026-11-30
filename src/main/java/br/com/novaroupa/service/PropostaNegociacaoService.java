package br.com.novaroupa.service;

import br.com.novaroupa.dto.PropostaCadastroDTO;
import br.com.novaroupa.dto.PropostaResponseDTO;
import br.com.novaroupa.dto.PropostaStatusDTO;
import br.com.novaroupa.model.LoteRetalho;
import br.com.novaroupa.model.ModalidadeEntrega;
import br.com.novaroupa.model.PropostaNegociacao;
import br.com.novaroupa.model.StatusLote;
import br.com.novaroupa.model.StatusPropostaNegociacao;
import br.com.novaroupa.model.Usuario;
import br.com.novaroupa.repository.LoteRetalhoRepository;
import br.com.novaroupa.repository.PropostaNegociacaoRepository;
import br.com.novaroupa.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Orquestra o envio, consulta e decisão sobre propostas de negociação. */
@Service
public class PropostaNegociacaoService {
    private final PropostaNegociacaoRepository propostaRepository;
    private final LoteRetalhoRepository loteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PropostaValidacaoService validacaoService;
    private final ApplicationEventPublisher eventPublisher;
    private final NotificacaoRealtimeService notificacoes;
    private final LogisticaService logisticaService;

    @Autowired
    public PropostaNegociacaoService(PropostaNegociacaoRepository propostaRepository,
                                     LoteRetalhoRepository loteRepository, UsuarioRepository usuarioRepository,
                                     PropostaValidacaoService validacaoService,
                                     ApplicationEventPublisher eventPublisher,
                                     NotificacaoRealtimeService notificacoes,
                                     LogisticaService logisticaService) {
        this.propostaRepository = propostaRepository;
        this.loteRepository = loteRepository;
        this.usuarioRepository = usuarioRepository;
        this.validacaoService = validacaoService;
        this.eventPublisher = eventPublisher;
        this.notificacoes = notificacoes;
        this.logisticaService = logisticaService;
    }

    /** Construtor mantido para testes unitários que não exercitam notificações nem logística. */
    public PropostaNegociacaoService(PropostaNegociacaoRepository propostaRepository,
                                     LoteRetalhoRepository loteRepository, UsuarioRepository usuarioRepository,
                                     PropostaValidacaoService validacaoService,
                                     ApplicationEventPublisher eventPublisher) {
        this(propostaRepository, loteRepository, usuarioRepository, validacaoService, eventPublisher,
                new NotificacaoRealtimeService(), null);
    }

    @Transactional
    public PropostaResponseDTO criar(PropostaCadastroDTO dados, String username) {
        Usuario comprador = usuario(username);
        LoteRetalho lote = loteRepository.findById(dados.loteId()).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lote não encontrado"));
        if (lote.getStatus() != StatusLote.DISPONIVEL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Lote não está disponível");
        }
        validacaoService.validar(lote, dados);
        if (Objects.equals(lote.getVendedor().getId(), comprador.getId())
                && lote.getVendedor().getUsername().equals(comprador.getUsername())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vendedor não pode propor ao próprio lote");
        }
        PropostaNegociacao novaProposta = new PropostaNegociacao(
                lote, comprador, dados.mensagem(), dados.telefoneContato(),
                dados.valorOfertado(), dados.quantidadeKgSolicitada());
        aplicarLogistica(novaProposta, dados);
        PropostaNegociacao proposta = propostaRepository.save(novaProposta);
        Map<String, Object> dadosNotificacao = new HashMap<>();
        dadosNotificacao.put("propostaId", proposta.getId());
        dadosNotificacao.put("loteId", lote.getId());
        notificacoes.publicar(lote.getVendedor().getUsername(), "nova-proposta",
                "Você recebeu uma nova proposta para o lote #" + lote.getId(), dadosNotificacao);
        return PropostaResponseDTO.de(proposta);
    }

    @Transactional
    public PropostaResponseDTO criarContraproposta(Long originalId, PropostaCadastroDTO dados, String username) {
        PropostaNegociacao original = propostaRepository.findById(originalId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proposta original não encontrada"));
        Usuario autor = usuario(username);
        if (!original.getComprador().getUsername().equals(username)
                && !original.getLote().getVendedor().getUsername().equals(username)) {
            throw new AccessDeniedException("Somente participantes podem enviar contrapropostas");
        }
        if (original.getStatus() != StatusPropostaNegociacao.PENDENTE
                || original.getLote().getStatus() != StatusLote.DISPONIVEL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A negociação não está disponível para contraproposta");
        }
        if (!original.getLote().getId().equals(dados.loteId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A contraproposta deve permanecer no mesmo lote");
        }
        PropostaNegociacao proposta = new PropostaNegociacao(original.getLote(), original.getComprador(),
                dados.mensagem(), dados.telefoneContato(), dados.valorOfertado(), dados.quantidadeKgSolicitada());
        proposta.setPropostaOriginal(original);
        aplicarLogistica(proposta, dados);
        PropostaNegociacao salva = propostaRepository.save(proposta);
        publicarNotificacaoContraproposta(original, autor, salva);
        return PropostaResponseDTO.de(salva);
    }

    private void publicarNotificacaoContraproposta(PropostaNegociacao original, Usuario autor, PropostaNegociacao nova) {
        String destinatario = autor.getUsername().equals(original.getComprador().getUsername())
                ? original.getLote().getVendedor().getUsername() : original.getComprador().getUsername();
        Map<String, Object> dados = new HashMap<>();
        dados.put("propostaId", nova.getId()); dados.put("propostaOriginalId", original.getId());
        notificacoes.publicar(destinatario, "nova-contraproposta", "Você recebeu uma contraproposta", dados);
    }

    @Transactional(readOnly = true)
    public List<PropostaResponseDTO> minhas(String username) {
        Usuario comprador = usuario(username);
        return propostaRepository.findByComprador(comprador).stream().map(PropostaResponseDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public List<PropostaResponseDTO> recebidas(String username) {
        Usuario vendedor = usuario(username);
        return propostaRepository.findByLoteVendedor(vendedor).stream().map(PropostaResponseDTO::de).toList();
    }

    @Transactional
    public PropostaResponseDTO atualizarStatus(Long id, PropostaStatusDTO dados, String username) {
        PropostaNegociacao proposta = propostaRepository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proposta não encontrada"));
        if (!proposta.getLote().getVendedor().getUsername().equals(username)) {
            throw new AccessDeniedException("Somente o vendedor do lote pode decidir a proposta");
        }
        if (dados.status() != StatusPropostaNegociacao.ACEITA
                && dados.status() != StatusPropostaNegociacao.RECUSADA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status deve ser ACEITA ou RECUSADA");
        }
        if (proposta.getStatus() != StatusPropostaNegociacao.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Proposta já foi decidida");
        }
        LoteRetalho lote = proposta.getLote();
        if (dados.status() == StatusPropostaNegociacao.ACEITA) {
            if (lote.getStatus() != StatusLote.DISPONIVEL) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Lote não está disponível para venda");
            }
            // Aceite representa venda imediata: o lote não pode mais ser oferecido.
            lote.setStatus(StatusLote.FINALIZADO);
            loteRepository.save(lote);
        }
        proposta.setStatus(dados.status());
        PropostaNegociacao salva = propostaRepository.save(proposta);
        if (dados.status() == StatusPropostaNegociacao.ACEITA) {
            publicarEventoAceite(salva);
        }
        Map<String, Object> dadosNotificacao = new HashMap<>();
        dadosNotificacao.put("propostaId", salva.getId());
        dadosNotificacao.put("loteId", lote.getId());
        dadosNotificacao.put("status", dados.status().name());
        notificacoes.publicar(proposta.getComprador().getUsername(), "proposta-atualizada",
                "Sua proposta foi " + dados.status().name().toLowerCase(), dadosNotificacao);
        return PropostaResponseDTO.de(salva);
    }

    @Transactional
    public PropostaResponseDTO informarRastreio(Long id, String codigoRastreio, String username) {
        if (codigoRastreio == null || codigoRastreio.trim().length() < 4 || codigoRastreio.trim().length() > 80) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um código de rastreio válido");
        }
        PropostaNegociacao proposta = propostaRepository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proposta não encontrada"));
        if (!proposta.getLote().getVendedor().getUsername().equals(username)) {
            throw new AccessDeniedException("Somente o vendedor do lote pode informar o código de rastreio");
        }
        if (proposta.getStatus() != StatusPropostaNegociacao.ACEITA
                && proposta.getStatus() != StatusPropostaNegociacao.CONCLUIDA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "O rastreio só pode ser informado em propostas aceitas ou concluídas");
        }
        proposta.setCodigoRastreio(codigoRastreio.trim().toUpperCase());
        PropostaNegociacao salva = propostaRepository.save(proposta);
        notificacoes.publicar(proposta.getComprador().getUsername(), "rastreio-atualizado",
                "Código de rastreio informado para a proposta #" + salva.getId() + ": " + salva.getCodigoRastreio(),
                Map.of("propostaId", salva.getId(), "codigoRastreio", salva.getCodigoRastreio()));
        return PropostaResponseDTO.de(salva);
    }

    private void publicarEventoAceite(PropostaNegociacao proposta) {
        LoteRetalho lote = proposta.getLote();
        Usuario vendedor = lote.getVendedor();
        Usuario comprador = proposta.getComprador();
        eventPublisher.publishEvent(new PropostaAceitaEvent(
                comprador.getEmail(), comprador.getNomeCompleto(), lote.getTipoTecido().name(),
                lote.getId(), proposta.getValorOfertado(), proposta.getQuantidadeKg(), lote.getLocalizacao(),
                vendedor.getNomeCompleto(), vendedor.getEmail(), vendedor.getTelefoneContato()));
    }

    private void aplicarLogistica(PropostaNegociacao proposta, PropostaCadastroDTO dados) {
        ModalidadeEntrega modalidade = dados.modalidadeEntrega() != null
                ? dados.modalidadeEntrega() : ModalidadeEntrega.RETIRADA_LOCAL;
        proposta.setModalidadeEntrega(modalidade);
        if (modalidade == ModalidadeEntrega.ENVIO_FRETE) {
            if (dados.cepEntrega() == null || dados.cepEntrega().replaceAll("\\D", "").length() != 8) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Informe um CEP válido de 8 dígitos para envio com frete");
            }
            proposta.setCepEntrega(dados.cepEntrega().trim());
            if (logisticaService != null) {
                var cotacao = logisticaService.consultarCep(dados.cepEntrega(), dados.quantidadeKgSolicitada());
                proposta.setValorFrete(cotacao.freteEstimado());
                String enderecoInformado = dados.enderecoEntrega();
                if (enderecoInformado != null && !enderecoInformado.isBlank()) {
                    proposta.setEnderecoEntrega(enderecoInformado.trim());
                } else {
                    proposta.setEnderecoEntrega(
                            String.join(" — ", java.util.stream.Stream.of(
                                    cotacao.logradouro(), cotacao.bairro(), cotacao.localidade() + "/" + cotacao.uf()
                            ).filter(s -> s != null && !s.isBlank()).toList()));
                }
            } else {
                proposta.setEnderecoEntrega(dados.enderecoEntrega());
                proposta.setValorFrete(dados.valorFrete() != null ? dados.valorFrete() : 0.0);
            }
        } else {
            proposta.setCepEntrega(null);
            proposta.setEnderecoEntrega(null);
            proposta.setValorFrete(0.0);
        }
    }

    private Usuario usuario(String username) {
        return usuarioRepository.findByUsername(username).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Perfil local não encontrado"));
    }
}
