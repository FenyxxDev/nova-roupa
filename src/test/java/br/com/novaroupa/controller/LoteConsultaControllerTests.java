package br.com.novaroupa.controller;

import br.com.novaroupa.model.LoteRetalho;
import br.com.novaroupa.model.StatusLote;
import br.com.novaroupa.model.TipoPerfil;
import br.com.novaroupa.model.TipoTecido;
import br.com.novaroupa.model.Usuario;
import br.com.novaroupa.repository.LoteRetalhoRepository;
import br.com.novaroupa.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@TestPropertySource(properties = "spring.datasource.url=jdbc:sqlite:target/test-extensao.db")
class LoteConsultaControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LoteRetalhoRepository loteRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private Usuario vendedor;

    @BeforeEach
    void prepararDados() {
        loteRepository.deleteAll();
        vendedor = usuarioRepository.findByUsername("consulta-lotes-teste")
                .orElseGet(() -> usuarioRepository.save(
                        new Usuario("consulta-lotes-teste", TipoPerfil.VENDEDOR)));
    }

    @Test
    void filtrosCombinadosRetornamApenasLotesDisponiveisCorrespondentes() throws Exception {
        LoteRetalho correspondente = salvar(
                TipoTecido.ALGODAO, "Azul Royal", 50.0, "Caruaru, PE",
                StatusLote.DISPONIVEL, LocalDateTime.now().minusHours(1));
        salvar(TipoTecido.JEANS, "Azul", 50.0, "Caruaru, PE",
                StatusLote.DISPONIVEL, LocalDateTime.now());
        salvar(TipoTecido.ALGODAO, "Azul", 150.0, "Caruaru, PE",
                StatusLote.DISPONIVEL, LocalDateTime.now());
        salvar(TipoTecido.ALGODAO, "Azul", 50.0, "Caruaru, PE",
                StatusLote.RESERVADO, LocalDateTime.now());

        mockMvc.perform(get("/api/lotes")
                        .param("tipoTecido", "ALGODAO")
                        .param("cor", "AZUL")
                        .param("pesoMin", "10")
                        .param("pesoMax", "100")
                        .param("localizacao", "caruaru"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(correspondente.getId()))
                .andExpect(jsonPath("$.content[0].status").value("DISPONIVEL"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(10));
    }

    @Test
    void buscaSemResultadosRetornaPaginaVaziaComMetadados() throws Exception {
        mockMvc.perform(get("/api/lotes").param("tipoTecido", "VISCOSE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(10));
    }

    @Test
    void resultadosSaoOrdenadosPorDataDePublicacaoDecrescente() throws Exception {
        salvar(TipoTecido.JEANS, "Preto", 12.0, "Recife",
                StatusLote.DISPONIVEL, LocalDateTime.now().minusDays(1));
        LoteRetalho maisRecente = salvar(TipoTecido.VISCOSE, "Verde", 15.0, "Olinda",
                StatusLote.DISPONIVEL, LocalDateTime.now());

        mockMvc.perform(get("/api/lotes").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(maisRecente.getId()))
                .andExpect(jsonPath("$.content[0].dataPublicacao").exists());
    }

    @Test
    void consultaIncluiPrecoBasePorKgQuandoCadastrado() throws Exception {
        LoteRetalho lote = salvar(TipoTecido.JEANS, "Azul", 25.0, "Caruaru, PE",
                StatusLote.DISPONIVEL, LocalDateTime.now());
        lote.setPrecoBaseKg(18.75);
        loteRepository.save(lote);

        mockMvc.perform(get("/api/lotes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].precoBaseKg").value(18.75));
    }

    @Test
    void consultaMantemPrecoNuloQuandoLoteNaoTemPrecoBase() throws Exception {
        salvar(TipoTecido.ALGODAO, "Cru", 30.0, "Caruaru, PE",
                StatusLote.DISPONIVEL, LocalDateTime.now());

        mockMvc.perform(get("/api/lotes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].precoBaseKg").value(nullValue()));
    }

    @Test
    void rejeitaIntervaloDePesoInvertido() throws Exception {
        mockMvc.perform(get("/api/lotes").param("pesoMin", "20").param("pesoMax", "10"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejeitaTamanhoDePaginaAcimaDoLimite() throws Exception {
        mockMvc.perform(get("/api/lotes").param("size", "101"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejeitaNumeroDePaginaNegativo() throws Exception {
        mockMvc.perform(get("/api/lotes").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Parâmetros da requisição inválidos"));
    }

    private LoteRetalho salvar(TipoTecido tipo, String cor, double peso,
                               String localizacao, StatusLote status, LocalDateTime publicadaEm) {
        LoteRetalho lote = new LoteRetalho(vendedor, tipo, peso, cor, localizacao);
        lote.setStatus(status);
        ReflectionTestUtils.setField(lote, "dataPublicacao", publicadaEm);
        return loteRepository.save(lote);
    }
}
