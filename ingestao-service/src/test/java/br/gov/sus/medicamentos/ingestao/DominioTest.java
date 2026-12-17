package br.gov.sus.medicamentos.ingestao;

import static org.junit.jupiter.api.Assertions.*;

import br.gov.sus.medicamentos.ingestao.domain.Catmat;
import br.gov.sus.medicamentos.ingestao.domain.Estatistica;
import java.util.List;
import org.junit.jupiter.api.Test;

class DominioTest {
    @Test
    void converteCatmatDoEstoqueParaCodigoDoBps() {
        assertEquals("266863", Catmat.base("BR0266863U0062INAT"));
        assertEquals("267140", Catmat.base("BR0267140U0042"));
        assertEquals("355786", Catmat.base("BR0355786-1"));
        assertEquals("1234", Catmat.base("0001234"));
        assertNull(Catmat.base("XYZ"));
        assertNull(Catmat.base(null));
    }

    @Test
    void normalizaTextoSemAcento() {
        assertEquals("suspensao oral 40 mg/ml", Catmat.normalizar("  SUSPENSÃO   Oral 40 MG/ML "));
    }

    @Test
    void medianaImparParEOutlier() {
        assertEquals(3.0, Estatistica.mediana(List.of(5.0, 1.0, 3.0)));
        assertEquals(2.5, Estatistica.mediana(List.of(4.0, 1.0, 3.0, 2.0)));
        assertEquals(2.0, Estatistica.mediana(List.of(1.0, 2.0, 1000.0)));
        assertThrows(IllegalArgumentException.class, () -> Estatistica.mediana(List.of()));
    }
}
