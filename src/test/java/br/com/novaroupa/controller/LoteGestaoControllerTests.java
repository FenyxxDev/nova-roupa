package br.com.novaroupa.controller;

import br.com.novaroupa.model.StatusLote;
import br.com.novaroupa.repository.LoteRetalhoRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@TestPropertySource(properties = "spring.datasource.url=jdbc:sqlite:target/test-extensao.db")
class LoteGestaoControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LoteRetalhoRepository lotes;

    @BeforeEach
    void limparLotes() {
        lotes.deleteAll();
    }

    @Test
    void compradorNaoPodeListarNemAlterarLotesDoVendedor() throws Exception {
        String tokenVendedor = obterToken("vendedor", "vendedor-demo-123");
        String tokenComprador = obterToken("comprador", "comprador-demo-123");
        Long id = criarLote(tokenVendedor);

        mockMvc.perform(get("/api/lotes/meus").header("Authorization", "Bearer " + tokenComprador))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/lotes/{id}", id)
                        .header("Authorization", "Bearer " + tokenComprador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipoTecido\":\"ALGODAO\",\"pesoKg\":3.0,\"corPredominante\":\"Verde\",\"localizacao\":\"Recife\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/lotes/{id}/encerrar", id)
                        .header("Authorization", "Bearer " + tokenComprador))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejeitaPaginacaoForaDosLimites() throws Exception {
        String token = obterToken("vendedor", "vendedor-demo-123");
        mockMvc.perform(get("/api/lotes/meus").param("page", "-1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/lotes/meus").param("size", "101")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void impedeAlterarLoteEnquantoEstaEmNegociacao() throws Exception {
        String token = obterToken("vendedor", "vendedor-demo-123");
        Long id = criarLote(token);
        var lote = lotes.findById(id).orElseThrow();
        lote.setStatus(StatusLote.RESERVADO);
        lotes.save(lote);

        mockMvc.perform(put("/api/lotes/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipoTecido\":\"ALGODAO\",\"pesoKg\":3.0,\"corPredominante\":\"Verde\",\"localizacao\":\"Recife\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void exigeAutenticacaoParaListarLotesDoVendedor() throws Exception {
        mockMvc.perform(get("/api/lotes/meus")).andExpect(status().isUnauthorized());
    }

    @Test
    void vendedorConsultaListaAtualizaEEncerraSeusLotes() throws Exception {
        String token = obterToken("vendedor", "vendedor-demo-123");
        Long id = criarLote(token);

        mockMvc.perform(get("/api/lotes/meus").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(id))
                .andExpect(jsonPath("$.content[0].precoBaseKg").value(35.0));

        mockMvc.perform(get("/api/lotes/{id}", id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.vendedor").value("vendedor"));

        mockMvc.perform(put("/api/lotes/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoTecido":"ALGODAO",
                                  "pesoKg":6.0,
                                  "metragemAproximada":10.0,
                                  "precoBaseKg":20.0,
                                  "corPredominante":"Verde",
                                  "descricao":"Lote atualizado",
                                  "localizacao":"Caruaru, PE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.precoBaseKg").value(20.0))
                .andExpect(jsonPath("$.pesoKg").value(6.0));

        mockMvc.perform(patch("/api/lotes/{id}/encerrar", id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINALIZADO"));

        mockMvc.perform(put("/api/lotes/{id}", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoTecido":"ALGODAO",
                                  "pesoKg":6.0,
                                  "corPredominante":"Verde",
                                  "localizacao":"Caruaru, PE"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    private Long criarLote(String token) throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/lotes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoTecido":"ALGODAO",
                                  "pesoKg":4.5,
                                  "metragemAproximada":12.0,
                                  "precoBaseKg":35.0,
                                  "corPredominante":"Azul",
                                  "descricao":"Retalhos de algodão",
                                  "localizacao":"Recife"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(resultado.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private String obterToken(String usuario, String senha) throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + usuario + "\",\"password\":\"" + senha + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.token");
    }
}
