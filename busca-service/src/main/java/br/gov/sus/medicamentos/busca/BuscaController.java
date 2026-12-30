package br.gov.sus.medicamentos.busca;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Busca", description = "Onde encontrar um medicamento perto do paciente")
public class BuscaController {

    private final BuscaService busca;

    public BuscaController(BuscaService busca) {
        this.busca = busca;
    }

    @Operation(summary = "Unidades com o medicamento em estoque, da mais próxima para a mais distante do CEP",
            description = "Aceita nome sem acento e com erro de digitação. Lotes vencidos não contam.")
    @GetMapping("/busca")
    public List<BuscaService.Unidade> buscar(@RequestParam String medicamento, @RequestParam String cep) {
        return busca.buscar(medicamento, cep);
    }
}
