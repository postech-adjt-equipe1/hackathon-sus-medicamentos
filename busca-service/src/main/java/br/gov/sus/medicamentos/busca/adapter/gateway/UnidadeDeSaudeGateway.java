package br.gov.sus.medicamentos.busca.adapter.gateway;

import br.gov.sus.medicamentos.busca.adapter.datasource.IEstoqueDataSource;
import br.gov.sus.medicamentos.busca.adapter.datasource.LoteEmEstoqueDTO;
import br.gov.sus.medicamentos.busca.entity.Cep;
import br.gov.sus.medicamentos.busca.entity.Coordenada;
import br.gov.sus.medicamentos.busca.entity.Endereco;
import br.gov.sus.medicamentos.busca.entity.ItemDeEstoque;
import br.gov.sus.medicamentos.busca.entity.LocalDoPaciente;
import br.gov.sus.medicamentos.busca.entity.Lote;
import br.gov.sus.medicamentos.busca.entity.UnidadeDeSaude;
import br.gov.sus.medicamentos.busca.usecase.gateway.IUnidadeDeSaudeGateway;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public class UnidadeDeSaudeGateway implements IUnidadeDeSaudeGateway {

    private final IEstoqueDataSource dataSource;

    public UnidadeDeSaudeGateway(IEstoqueDataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<Coordenada> buscarPosicoesNaRegiao(Cep cep) {
        return dataSource.buscarPosicoesPorPrefixoDeCep(cep.regiao()).stream()
                .map(p -> Coordenadas.ouNull(p.latitude(), p.longitude())).filter(Objects::nonNull).toList();
    }

    @Override
    public Optional<UnidadeDeSaude> buscarPorCnes(long codigoCnes) {
        return dataSource.buscarUnidade(codigoCnes).map(u -> UnidadeDeSaude.create(u.codigoCnes(), u.nome(),
                new Endereco(u.logradouro(), u.numero(), u.bairro(), u.municipio(), u.uf()), u.telefone(),
                u.codigoMunicipio(), Coordenadas.ouNull(u.latitude(), u.longitude()), null, List.of()));
    }

    @Override
    public List<UnidadeDeSaude> buscarComMedicamento(String medicamento, LocalDoPaciente local) {
        var c = local.coordenada();
        var lotes = dataSource.buscarLotes(medicamento, local.codigoMunicipio(), c == null ? null : c.latitude(),
                c == null ? null : c.longitude(), UnidadeDeSaude.RAIO_DE_ATENDIMENTO_KM);
        return agruparMantendoOrdem(lotes, LoteEmEstoqueDTO::codigoCnes).stream().map(UnidadeDeSaudeGateway::paraUnidade).toList();
    }

    private static UnidadeDeSaude paraUnidade(List<LoteEmEstoqueDTO> linhas) {
        var u = linhas.get(0);
        return UnidadeDeSaude.create(u.codigoCnes(), u.nome(),
                new Endereco(u.logradouro(), u.numero(), u.bairro(), u.municipio(), u.uf()), u.telefone(),
                u.codigoMunicipio(), Coordenadas.ouNull(u.latitude(), u.longitude()), u.dataColeta(),
                agruparMantendoOrdem(linhas, LoteEmEstoqueDTO::codigoCatmat).stream().map(UnidadeDeSaudeGateway::paraItem).toList());
    }

    private static ItemDeEstoque paraItem(List<LoteEmEstoqueDTO> linhas) {
        return new ItemDeEstoque(linhas.get(0).codigoCatmat(), linhas.get(0).descricao(),
                linhas.stream().map(l -> new Lote(l.quantidade(), l.dataValidade())).toList());
    }

    private static <K> Collection<List<LoteEmEstoqueDTO>> agruparMantendoOrdem(List<LoteEmEstoqueDTO> linhas,
                                                                  Function<LoteEmEstoqueDTO, K> chave) {
        return linhas.stream().collect(Collectors.groupingBy(chave, LinkedHashMap::new, Collectors.toList())).values();
    }
}
