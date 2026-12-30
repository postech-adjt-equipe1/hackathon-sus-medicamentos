package br.gov.sus.medicamentos.busca.usecase.dto;

import br.gov.sus.medicamentos.busca.entity.LocalDoPaciente;
import br.gov.sus.medicamentos.busca.entity.UnidadeDeSaude;
import java.util.List;

public record ResultadoDaBusca(LocalDoPaciente local, List<UnidadeDeSaude> unidades) {}
