package br.com.novaroupa.service;

import br.com.novaroupa.dto.CepEnderecoDTO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Set;

/** Consulta real à API pública ViaCEP com cálculo estimado de frete por região e peso. */
@Service
public class LogisticaService {

    private static final Logger LOGGER = LoggerFactory.getLogger(LogisticaService.class);
    private static final Set<String> NORDESTE = Set.of("PE", "PB", "AL", "RN", "CE", "BA", "SE", "PI", "MA");
    private static final Set<String> SUDESTE_CENTRO = Set.of("SP", "RJ", "MG", "ES", "DF", "GO", "MT", "MS");

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public LogisticaService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .build();
    }

    public CepEnderecoDTO consultarCep(String cepBruto, Double pesoKg) {
        String cep = cepBruto == null ? "" : cepBruto.replaceAll("\\D", "");
        if (cep.length() != 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CEP deve conter 8 dígitos numéricos");
        }

        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://viacep.com.br/ws/" + cep + "/json/"))
                    .timeout(Duration.ofSeconds(8))
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Serviço ViaCEP indisponível no momento");
            }

            JsonNode root = objectMapper.readTree(resp.body());
            if (root.path("erro").asBoolean(false)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "CEP não encontrado");
            }

            String uf = root.path("uf").asText("");
            double peso = (pesoKg != null && pesoKg > 0) ? pesoKg : 5.0;
            double frete = calcularFrete(uf, peso);
            int prazo = calcularPrazo(uf);

            return new CepEnderecoDTO(
                    root.path("cep").asText(cep),
                    root.path("logradouro").asText(""),
                    root.path("bairro").asText(""),
                    root.path("localidade").asText(""),
                    uf,
                    frete,
                    prazo
            );
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            LOGGER.error("Erro ao consultar ViaCEP para cep={}", cep, e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Não foi possível consultar o CEP");
        }
    }

    private double calcularFrete(String uf, double pesoKg) {
        double base;
        double adicionalPorKg;
        if ("PE".equalsIgnoreCase(uf)) {
            base = 14.90;
            adicionalPorKg = 0.85;
        } else if (NORDESTE.contains(uf.toUpperCase())) {
            base = 22.50;
            adicionalPorKg = 1.20;
        } else if (SUDESTE_CENTRO.contains(uf.toUpperCase())) {
            base = 31.00;
            adicionalPorKg = 1.65;
        } else {
            base = 39.90;
            adicionalPorKg = 2.10;
        }
        return Math.round((base + (pesoKg * adicionalPorKg)) * 100.0) / 100.0;
    }

    private int calcularPrazo(String uf) {
        if ("PE".equalsIgnoreCase(uf)) return 2;
        if (NORDESTE.contains(uf.toUpperCase())) return 4;
        if (SUDESTE_CENTRO.contains(uf.toUpperCase())) return 6;
        return 9;
    }
}
