package br.com.novaroupa.controller;

import br.com.novaroupa.repository.LoteRetalhoRepository;
import br.com.novaroupa.service.FotoLoteStorageService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:sqlite:target/test-extensao.db",
        "app.storage.dir=target/test-uploads"
})
class FotoLoteControllerTests {

    private static final Path DIRETORIO = Path.of("target/test-uploads");
    private static final byte[] PNG_1X1 = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/p7sAAAAASUVORK5CYII=");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LoteRetalhoRepository lotes;

    @BeforeEach
    void limparEstado() throws Exception {
        lotes.deleteAll();
        if (Files.exists(DIRETORIO)) {
            try (var arquivos = Files.list(DIRETORIO)) {
                arquivos.forEach(path -> {
                    try { Files.deleteIfExists(path); } catch (Exception ignored) { }
                });
            }
        }
    }

    @Test
    void compradorNaoPodeEnviarFotografiasParaLote() throws Exception {
        String tokenVendedor = obterToken("vendedor", "vendedor-demo-123");
        String tokenComprador = obterToken("comprador", "comprador-demo-123");
        Long loteId = criarLote(tokenVendedor);
        MockMultipartFile foto = new MockMultipartFile("fotos", "amostra.png", "image/png", PNG_1X1);

        mockMvc.perform(multipart("/api/lotes/{id}/fotos", loteId)
                        .file(foto).header("Authorization", "Bearer " + tokenComprador))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejeitaMaisDeTresFotosNoMesmoUpload() throws Exception {
        String token = obterToken("vendedor", "vendedor-demo-123");
        Long loteId = criarLote(token);
        MockMultipartFile foto1 = new MockMultipartFile("fotos", "a.png", "image/png", PNG_1X1);
        MockMultipartFile foto2 = new MockMultipartFile("fotos", "b.png", "image/png", PNG_1X1);
        MockMultipartFile foto3 = new MockMultipartFile("fotos", "c.png", "image/png", PNG_1X1);
        MockMultipartFile foto4 = new MockMultipartFile("fotos", "d.png", "image/png", PNG_1X1);

        mockMvc.perform(multipart("/api/lotes/{id}/fotos", loteId)
                        .file(foto1).file(foto2).file(foto3).file(foto4)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejeitaFotoMaiorQueDoisMegabytes() throws Exception {
        String token = obterToken("vendedor", "vendedor-demo-123");
        Long loteId = criarLote(token);
        byte[] grande = new byte[(int) FotoLoteStorageService.MAX_BYTES + 1];
        System.arraycopy(PNG_1X1, 0, grande, 0, PNG_1X1.length);
        MockMultipartFile foto = new MockMultipartFile("fotos", "grande.png", "image/png", grande);

        mockMvc.perform(multipart("/api/lotes/{id}/fotos", loteId)
                        .file(foto).header("Authorization", "Bearer " + token))
                .andExpect(status().is(413));
    }

    @Test
    void rejeitaNomeDeArquivoQueTenteSairDoDiretorioDeUploads() {
        FotoLoteStorageService storage = new FotoLoteStorageService(DIRETORIO.toString());
        assertThatThrownBy(() -> storage.localizar("../application.yml"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Foto não encontrada");
    }

    @Test
    void vendedorFazUploadEImagemFicaPublicamenteDisponivel() throws Exception {
        String token = obterToken();
        Long loteId = criarLote(token);
        MockMultipartFile foto = new MockMultipartFile("fotos", "amostra.png", "image/png", PNG_1X1);

        MvcResult resultado = mockMvc.perform(multipart("/api/lotes/{id}/fotos", loteId)
                        .file(foto)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        String url = JsonPath.read(resultado.getResponse().getContentAsString(), "$.urls[0]");
        org.assertj.core.api.Assertions.assertThat(url).matches("/api/uploads/[a-f0-9-]+\\.png");

        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "public,max-age=31536000,immutable"));
    }

    @Test
    void rejeitaArquivoSemContentType() throws Exception {
        String token = obterToken();
        Long loteId = criarLote(token);
        MockMultipartFile arquivo = new MockMultipartFile("fotos", "sem-tipo.bin", null, PNG_1X1);

        mockMvc.perform(multipart("/api/lotes/{id}/fotos", loteId)
                        .file(arquivo)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejeitaConteudoQueNaoCorrespondeAoMimeTypeDeImagem() throws Exception {
        String token = obterToken();
        Long loteId = criarLote(token);
        MockMultipartFile arquivo = new MockMultipartFile("fotos", "falso.png", "image/png", "texto disfarçado".getBytes());

        mockMvc.perform(multipart("/api/lotes/{id}/fotos", loteId)
                        .file(arquivo)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejeitaArquivoComTipoDeConteudoNaoPermitido() throws Exception {
        String token = obterToken();
        Long loteId = criarLote(token);
        MockMultipartFile arquivo = new MockMultipartFile("fotos", "arquivo.txt", "text/plain", "nao e imagem".getBytes());

        mockMvc.perform(multipart("/api/lotes/{id}/fotos", loteId)
                        .file(arquivo)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    private Long criarLote(String token) throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/lotes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipoTecido":"ALGODAO",
                                  "pesoKg":4.5,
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

    private String obterToken() throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"vendedor\",\"password\":\"vendedor-demo-123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.token");
    }
}
