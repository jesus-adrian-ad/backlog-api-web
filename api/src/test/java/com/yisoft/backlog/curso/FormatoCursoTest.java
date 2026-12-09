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

        CursoImportado curso = formato.leer(zip).cursos().getFirst();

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
                "lecciones/01-x.md", PaqueteDePrueba.leccion("x", "Equis", PaqueteDePrueba.REPASO_COMPLETO)))).cursos().getFirst();

        CursoImportado leido = formato.leer(formato.escribir(original)).cursos().getFirst();

        assertThat(leido).isEqualTo(original);
    }

    @Test
    void leeUnaRutaConVariosCursosYEjerciciosConNivelYCategoria() {
        String repaso = """
                ## Repaso

                :::autoevaluable categoria=estructuras nivel=intermedio
                Implementa la pila.
                ```java
                public class Ejercicio {
                }
                ```
                :::

                :::ejercicio nivel=entrevista
                Diseña la clave compuesta.
                :::
                """;
        byte[] zip = PaqueteDePrueba.zip(Map.of(
                "ruta.md", PaqueteDePrueba.ruta("java-senior", "Java senior", "base, avanzado, futuro"),
                "base/curso.md", PaqueteDePrueba.curso("base", "1.0", ""),
                "base/lecciones/01-a.md", PaqueteDePrueba.leccion("a", "A", repaso),
                "avanzado/curso.md", PaqueteDePrueba.curso("avanzado", "1.0", "base"),
                "avanzado/lecciones/01-b.md", PaqueteDePrueba.leccion("b", "B", "")));

        PaqueteImportado paquete = formato.leer(zip);

        assertThat(paquete.ruta()).isEqualTo(new RutaImportada("java-senior", "Java senior", "Descripción de la ruta.",
                List.of("base", "avanzado", "futuro")));
        assertThat(paquete.cursos()).extracting(CursoImportado::slug).containsExactly("avanzado", "base");
        List<ElementoRepaso> elementos = formato.repaso(paquete.cursos().get(1).lecciones().getFirst().repaso());
        assertThat(elementos).extracting(ElementoRepaso::nivel)
                .containsExactly(NivelEjercicio.INTERMEDIO, NivelEjercicio.ENTREVISTA);
        assertThat(elementos).extracting(ElementoRepaso::categoria)
                .containsExactly(CategoriaEjercicio.ESTRUCTURAS, CategoriaEjercicio.ENTREVISTA);
    }

    @Test
    void reportaAtributosInvalidosConLaCarpetaDelCurso() {
        String repaso = """
                ## Repaso

                :::autoevaluable nivel=experto
                ```java
                class X {}
                ```
                :::

                :::pregunta nivel=basico
                ¿Uno?
                - [x] Sí
                - [ ] No
                :::
                """;
        byte[] zip = PaqueteDePrueba.zip(Map.of(
                "ruta.md", PaqueteDePrueba.ruta("r", "R", "c"),
                "c/curso.md", PaqueteDePrueba.curso("c", "1.0", ""),
                "c/lecciones/01-a.md", PaqueteDePrueba.leccion("a", "A", repaso)));

        assertThatThrownBy(() -> formato.leer(zip))
                .isInstanceOfSatisfying(FormatoCursoInvalidoException.class, excepcion -> assertThat(excepcion.errores())
                        .containsKey("c/lecciones/01-a.md:14")
                        .containsKey("c/lecciones/01-a.md:20"));
    }

    @Test
    void rechazaArchivosQueNoSonZip() {
        assertThatThrownBy(() -> formato.leer("no soy un zip".getBytes()))
                .isInstanceOf(FormatoCursoInvalidoException.class);
    }
}
