package com.yisoft.backlog.curso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Lectura, validación y escritura del formato de paquete de curso.
 */
class FormatoCursoTest {

    private final FormatoCurso formato = new FormatoCurso();

    @Test
    void leePaqueteDentroDeUnaCarpetaConLosCincoTiposDeRepaso() {
        byte[] zip = PaqueteDePrueba.zip(Map.of(
                "testing/curso.md", PaqueteDePrueba.curso("testing", "1.0", "java-25"),
                "testing/lecciones/02-segunda.md", PaqueteDePrueba.leccion("segunda", "Segunda", ""),
                "testing/lecciones/01-primera.md", PaqueteDePrueba.leccion("primera", "Primera", PaqueteDePrueba.REPASO_COMPLETO)));

        CursoImportado curso = formato.leer(zip);

        assertThat(curso.slug()).isEqualTo("testing");
        assertThat(curso.previos()).containsExactly("java-25");
        assertThat(curso.lecciones()).extracting(LeccionImportada::slug).containsExactly("primera", "segunda");
        assertThat(curso.lecciones().getFirst().contenido()).doesNotContain(":::");
        List<ElementoRepaso> repaso = formato.repaso(curso.lecciones().getFirst().repaso());
        assertThat(repaso).extracting(ElementoRepaso::tipo).containsExactly(TipoRepaso.PREGUNTA, TipoRepaso.TARJETA,
                TipoRepaso.CASO, TipoRepaso.EJERCICIO, TipoRepaso.AUTOEVALUABLE);
        assertThat(repaso.getFirst().opciones()).extracting(OpcionRepaso::correcta).containsExactly(false, true);
        assertThat(repaso.getFirst().explicacion()).startsWith("Spring toma host");
        assertThat(repaso.get(1).respuesta()).isEqualTo("Porque arrancarlo es lento.");
        assertThat(repaso.get(3).enunciado()).contains("class EstadoInvalidoIT");
        assertThat(repaso.get(4).codigo()).contains("public class Ejercicio").doesNotContain("```");
    }

    @Test
    void reportaCadaErrorConArchivoYLinea() {
        String repasoMalo = """
                ## Repaso

                :::pregunta
                ¿Sin respuesta correcta?
                - [ ] Una
                - [ ] Otra
                :::

                :::tarjeta
                Solo frente
                :::

                :::magia
                No existe
                :::
                """;
        byte[] zip = PaqueteDePrueba.zip(Map.of(
                "curso.md", PaqueteDePrueba.curso("Curso Malo", "1.0", ""),
                "lecciones/01-a.md", PaqueteDePrueba.leccion("a", "A", repasoMalo)));

        assertThatThrownBy(() -> formato.leer(zip))
                .isInstanceOfSatisfying(FormatoCursoInvalidoException.class, excepcion -> assertThat(excepcion.errores())
                        .containsKey("curso.md")
                        .containsKey("lecciones/01-a.md:14")
                        .containsKey("lecciones/01-a.md:20")
                        .containsKey("lecciones/01-a.md:24"));
    }

    @Test
    void escribirYVolverALeerConservaElCurso() {
        CursoImportado original = formato.leer(PaqueteDePrueba.zip(Map.of(
                "curso.md", PaqueteDePrueba.curso("ida-y-vuelta", "2.1", "a, b"),
                "lecciones/01-x.md", PaqueteDePrueba.leccion("x", "Equis", PaqueteDePrueba.REPASO_COMPLETO))));

        CursoImportado leido = formato.leer(formato.escribir(original));

        assertThat(leido).isEqualTo(original);
    }

    @Test
    void rechazaArchivosQueNoSonZip() {
        assertThatThrownBy(() -> formato.leer("no soy un zip".getBytes()))
                .isInstanceOf(FormatoCursoInvalidoException.class);
    }
}
