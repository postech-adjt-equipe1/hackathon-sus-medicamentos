package br.gov.sus.medicamentos.busca;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "br.gov.sus.medicamentos.busca", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquiteturaTest {

    @ArchTest
    static final ArchRule entidadesNaoDependemDeNinguem = classes().that().resideInAPackage("..busca.entity..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..busca.entity..");

    @ArchTest
    static final ArchRule casosDeUsoSoConhecemEntidades = classes().that().resideInAPackage("..busca.usecase..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..busca.entity..", "..busca.usecase..");

    @ArchTest
    static final ArchRule adaptadoresNaoConhecemInfraestrutura = classes().that().resideInAPackage("..busca.adapter..")
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage("java..", "..busca.entity..", "..busca.usecase..", "..busca.adapter..");
}
