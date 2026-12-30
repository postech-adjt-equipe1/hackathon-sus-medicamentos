package br.gov.sus.medicamentos.busca.adapter.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.gov.sus.medicamentos.busca.usecase.dto.MensagemDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class InterpretadorDeMensagemTest {

    @ParameterizedTest
    @DisplayName("Separa o medicamento e o CEP de uma frase comum")
    @CsvSource(delimiter = '|', value = {
            "tem amoxicilina perto do centro?        | amoxicilina       |",
            "Tem amoxicilina perto do 90040-010?     | amoxicilina       | 90040-010",
            "Olá, bom dia! Onde encontro dipirona    | dipirona          |",
            "perto do 90040010 tem amoxicilina?      | amoxicilina       | 90040010",
            "aqui tem dipirona sódica?               | dipirona sódica   |",
            "amoxicilina 500 mg, CEP 90.040-010      | amoxicilina 500 mg | 90.040-010",
            "clavulanato 12,5 mg                     | clavulanato 12,5 mg |",
            "90040 010                               |                   | 90040 010",
            "9004001                                 |                   | 9004001",
            "oi, tudo                                | tudo              |",
            "bom dia!                                |                   |",
            "' amoxicilina 90040010'                 | amoxicilina       | 90040010",
            "👍                                      | 👍                |"})
    void interpreta(String texto, String medicamento, String cep) {
        assertEquals(new MensagemDTO(1, medicamento, cep), InterpretadorDeMensagem.interpretar(1, texto));
    }
}
