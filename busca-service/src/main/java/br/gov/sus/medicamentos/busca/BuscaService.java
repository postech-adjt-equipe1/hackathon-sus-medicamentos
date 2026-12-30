package br.gov.sus.medicamentos.busca;

import br.gov.sus.medicamentos.busca.BrasilApiClient.Local;
import br.gov.sus.medicamentos.busca.BuscaRepository.Linha;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BuscaService {

    private static final int MAX_UNIDADES = 10;

    private final BrasilApiClient brasilApi;
    private final BuscaRepository repo;

    public BuscaService(BrasilApiClient brasilApi, BuscaRepository repo) {
        this.brasilApi = brasilApi;
        this.repo = repo;
    }

    public record Item(String codigoCatmat, String descricao, double quantidade) {}

    public record Unidade(long codigoCnes, String nome, String logradouro, String numero, String bairro,
                          String municipio, String uf, String telefone, Double distanciaKm, LocalDate dataColeta,
                          List<Item> itens) {}

    public List<Unidade> buscar(String medicamento, String cep) {
        String termo = medicamento.trim();
        if (termo.length() < 3) throw erro(HttpStatus.BAD_REQUEST, "Informe ao menos 3 letras do medicamento");
        String digitos = cep.replaceAll("[\\s.-]", "");
        if (!digitos.matches("[0-9]{8}")) throw erro(HttpStatus.BAD_REQUEST, "CEP deve ter 8 dígitos");

        var hoje = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        return repo.buscar(termo, localizar(digitos), hoje).stream()
                .collect(Collectors.groupingBy(Linha::codigoCnes, LinkedHashMap::new, Collectors.toList()))
                .values().stream().limit(MAX_UNIDADES).map(BuscaService::unidade).toList();
    }

    private Local localizar(String cep) {
        try {
            return brasilApi.localizar(cep);
        } catch (HttpClientErrorException.NotFound e) {
            throw erro(HttpStatus.NOT_FOUND, "CEP não encontrado");
        } catch (RestClientException | CallNotPermittedException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Consulta de CEP indisponível, tente de novo", e);
        }
    }

    private static Unidade unidade(List<Linha> linhas) {
        var u = linhas.get(0);
        return new Unidade(u.codigoCnes(), u.nome(), u.logradouro(), u.numero(), u.bairro(), u.municipio(), u.uf(),
                u.telefone(), u.distanciaKm(), u.dataColeta(),
                linhas.stream().map(l -> new Item(l.codigoCatmat(), l.descricao(), l.quantidade())).toList());
    }

    private static ResponseStatusException erro(HttpStatus status, String mensagem) {
        return new ResponseStatusException(status, mensagem);
    }
}
