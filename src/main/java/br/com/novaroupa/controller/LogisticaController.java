package br.com.novaroupa.controller;

import br.com.novaroupa.dto.CepEnderecoDTO;
import br.com.novaroupa.service.LogisticaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de logística: consulta real ao ViaCEP e estimativa de frete. */
@RestController
@RequestMapping("/api/logistica")
public class LogisticaController {

    private final LogisticaService service;

    public LogisticaController(LogisticaService service) {
        this.service = service;
    }

    @GetMapping("/cep/{cep}")
    public CepEnderecoDTO consultarCep(@PathVariable String cep,
                                       @RequestParam(required = false) Double pesoKg) {
        return service.consultarCep(cep, pesoKg);
    }
}
