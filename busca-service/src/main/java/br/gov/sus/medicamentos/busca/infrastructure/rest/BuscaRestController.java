package br.gov.sus.medicamentos.busca.infrastructure.rest;

import br.gov.sus.medicamentos.busca.adapter.controller.BuscaController;
import br.gov.sus.medicamentos.busca.adapter.presenter.BuscaRespostaDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/busca")
@Tag(name = "Busca", description = "Onde encontrar um medicamento perto do paciente")
public class BuscaRestController {

    private final BuscaController controller;

    public BuscaRestController(BuscaController controller) {
        this.controller = controller;
    }

    @Operation(summary = "Unidades com o medicamento em estoque, da mais próxima para a mais distante do CEP",
            description = "Aceita nome sem acento e com erro de digitação. Lotes vencidos não contam. A distância é "
                    + "aproximada; origemDaPosicao diz de onde ela foi medida.")
    @GetMapping
    public BuscaRespostaDTO buscar(@RequestParam String medicamento, @RequestParam String cep) {
        return controller.buscar(medicamento, cep);
    }
}
