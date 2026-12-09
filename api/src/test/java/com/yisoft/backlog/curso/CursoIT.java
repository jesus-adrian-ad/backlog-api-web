package com.yisoft.backlog.curso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.yisoft.backlog.soporte.PruebaIntegracion;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Módulo de cursos de punta a punta: importar y reimportar conservando avance, paquetes de ruta completa, errores de formato,
 * rutas con previos y estados, ciclos, exportación, metas y notas vinculadas a lecciones.
 */
class CursoIT extends PruebaIntegracion {

    @Autowired
    private MockMvc mvc;

    private String sufijo;

    @BeforeEach
    void prepararSufijo() {
        sufijo = UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void reimportarConservaElAvanceDeLasLeccionesQueSiguenExistiendo() throws Exception {
        String id = "spring-" + sufijo;
        String importado = importar(paquete(id, "1.0", "", "uno", "dos", "tres")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.cursos[0].cambios.cursoNuevo").value(true))
                .andExpect(jsonPath("$.cursos[0].curso.totalLecciones").value(3))
                .andReturn().getResponse().getContentAsString();
        long cursoId = idDe(importado, "$.cursos[0].curso.id");
        List<Integer> lecciones = JsonPath.read(consultarCurso(cursoId), "$.lecciones[*].id");
        marcar(lecciones.get(0), true).andExpect(jsonPath("$.completada").value(true));
        marcar(lecciones.get(1), true);

        importar(paquete(id, "1.1", "", "uno", "tres", "cuatro")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.cursos[0].cambios.cursoNuevo").value(false))
                .andExpect(jsonPath("$.cursos[0].cambios.nuevas").value(1))
                .andExpect(jsonPath("$.cursos[0].cambios.actualizadas").value(2))
                .andExpect(jsonPath("$.cursos[0].cambios.eliminadas").value(1))
                .andExpect(jsonPath("$.cursos[0].cambios.avanceConservado").value(1))
                .andExpect(jsonPath("$.cursos[0].curso.version").value("1.1"))
                .andExpect(jsonPath("$.cursos[0].curso.leccionesHechas").value(1))
                .andExpect(jsonPath("$.cursos[0].curso.avance").value(33));
        mvc.perform(get("/api/v1/cursos/" + cursoId).with(jwt()))
                .andExpect(jsonPath("$.lecciones[*].slug").value(contains("uno", "tres", "cuatro")))
                .andExpect(jsonPath("$.siguiente.titulo").value("Lección tres"));
    }

    @Test
    void leccionDevuelveContenidoRepasoYNavegacion() throws Exception {
        long cursoId = idDe(importar(paquete("repaso-" + sufijo, "1.0", "", "a", "b")).andReturn().getResponse()
                .getContentAsString(), "$.cursos[0].curso.id");
        List<Integer> lecciones = JsonPath.read(consultarCurso(cursoId), "$.lecciones[*].id");

        mvc.perform(get("/api/v1/lecciones/" + lecciones.get(0)).with(jwt()))
                .andExpect(jsonPath("$.numero").value(1))
                .andExpect(jsonPath("$.anteriorId").isEmpty())
                .andExpect(jsonPath("$.siguienteId").value(lecciones.get(1)))
                .andExpect(jsonPath("$.repaso[*].tipo").value(contains("PREGUNTA", "TARJETA", "CASO", "EJERCICIO",
                        "AUTOEVALUABLE")))
                .andExpect(jsonPath("$.contenido").value(not(containsString(":::"))));
    }

    @Test
    void formatoInvalidoRespondeConErroresPorArchivo() throws Exception {
        byte[] malo = PaqueteDePrueba.zip(Map.of("curso.md", "sin encabezado", "lecciones/01-a.md", "tampoco"));

        importar(malo).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Formato de curso inválido"))
                .andExpect(jsonPath("$.errores", hasKey("curso.md:1")))
                .andExpect(jsonPath("$.errores", hasKey("lecciones/01-a.md:1")));
    }

    @Test
    void rutaCalculaEstadosPorPreviosYRechazaCiclos() throws Exception {
        String base = "base-" + sufijo;
        long baseId = idDe(importar(paquete(base, "1.0", "", "x")).andReturn().getResponse().getContentAsString(), "$.cursos[0].curso.id");
        long avanzadoId = idDe(importar(paquete("avanzado-" + sufijo, "1.0", base, "y")).andReturn().getResponse()
                .getContentAsString(), "$.cursos[0].curso.id");
        long rutaId = idDe(enviar(post("/api/v1/rutas"), "{\"nombre\": \"Ruta " + sufijo + "\"}"), "$.id");
        enviar(post("/api/v1/rutas/" + rutaId + "/cursos"), "{\"cursoId\": " + baseId + "}");
        enviar(post("/api/v1/rutas/" + rutaId + "/cursos"), "{\"cursoId\": " + avanzadoId + "}");

        mvc.perform(get("/api/v1/rutas/" + rutaId).with(jwt()))
                .andExpect(jsonPath("$.nodos[?(@.id == " + avanzadoId + ")].estado").value(contains("PENDIENTE")))
                .andExpect(jsonPath("$.nodos[?(@.id == " + avanzadoId + ")].previos[0]").value(contains((int) baseId)))
                .andExpect(jsonPath("$.nodos[?(@.id == " + baseId + ")].estado").value(contains("LISTO")));
        Integer leccionBase = JsonPath.read(consultarCurso(baseId), "$.lecciones[0].id");
        marcar(leccionBase, true);
        mvc.perform(get("/api/v1/rutas/" + rutaId).with(jwt()))
                .andExpect(jsonPath("$.avance").value(50))
                .andExpect(jsonPath("$.nodos[?(@.id == " + baseId + ")].estado").value(contains("COMPLETADO")))
                .andExpect(jsonPath("$.nodos[?(@.id == " + avanzadoId + ")].estado").value(contains("LISTO")));

        mvc.perform(conJson(put("/api/v1/cursos/" + baseId + "/previos"), "{\"cursoIds\": [" + avanzadoId + "]}"))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void exportarGeneraUnPaqueteQueSePuedeVolverAImportar() throws Exception {
        String id = "exporta-" + sufijo;
        long cursoId = idDe(importar(paquete(id, "3.0", "", "a", "b")).andReturn().getResponse().getContentAsString(),
                "$.cursos[0].curso.id");

        byte[] zip = mvc.perform(get("/api/v1/cursos/" + cursoId + "/exportar").with(jwt()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(PaqueteDePrueba.leer(zip)).containsKeys("curso.md", "lecciones/01-a.md", "lecciones/02-b.md");
        importar(zip).andExpect(jsonPath("$.cursos[0].cambios.actualizadas").value(2))
                .andExpect(jsonPath("$.cursos[0].cambios.nuevas").value(0));
    }

    @Test
    void metaCalculaElRitmoYUnaNotaSeVinculaALaLeccion() throws Exception {
        long cursoId = idDe(importar(paquete("meta-" + sufijo, "1.0", "", "a", "b", "c")).andReturn().getResponse()
                .getContentAsString(), "$.cursos[0].curso.id");
        mvc.perform(conJson(put("/api/v1/cursos/" + cursoId + "/meta"),
                        "{\"meta\": \"" + LocalDate.now().plusDays(14) + "\"}"))
                .andExpect(jsonPath("$.meta.leccionesRestantes").value(3))
                .andExpect(jsonPath("$.meta.leccionesPorSemana").value(2))
                .andExpect(jsonPath("$.meta.vencida").value(false));

        Integer leccion = JsonPath.read(consultarCurso(cursoId), "$.lecciones[0].id");
        long nota = idDe(enviar(post("/api/v1/notas"),
                "{\"titulo\": \"Apunte\", \"contenido\": \"\", \"leccionId\": " + leccion + "}"), "$.id");
        mvc.perform(get("/api/v1/notas").param("leccionId", String.valueOf(leccion)).with(jwt()))
                .andExpect(jsonPath("$.contenido[*].id").value(contains((int) nota)))
                .andExpect(jsonPath("$.contenido[0].vinculo.tipo").value("LECCION"));
    }

    @Test
    void paqueteDeRutaCreaCursosYRutaYAlReimportarConservaAvanceYMeta() throws Exception {
        String ruta = "ruta-" + sufijo;
        String uno = "uno-" + sufijo;
        String dos = "dos-" + sufijo;
        String pendiente = "pendiente-" + sufijo;
        Map<String, String> archivos = new LinkedHashMap<>();
        archivos.put("ruta.md", PaqueteDePrueba.ruta(ruta, "Ruta importada " + sufijo, uno + ", " + dos + ", " + pendiente));
        archivos.put(uno + "/curso.md", PaqueteDePrueba.curso(uno, "1.0", ""));
        archivos.put(uno + "/lecciones/01-a.md", PaqueteDePrueba.leccion("a", "A", PaqueteDePrueba.REPASO_COMPLETO));
        archivos.put(dos + "/curso.md", PaqueteDePrueba.curso(dos, "1.0", uno));
        archivos.put(dos + "/lecciones/01-b.md", PaqueteDePrueba.leccion("b", "B", ""));

        String primera = importar(PaqueteDePrueba.zip(archivos)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.rutaNueva").value(true))
                .andExpect(jsonPath("$.ruta.nombre").value("Ruta importada " + sufijo))
                .andExpect(jsonPath("$.ruta.cursos").value(2))
                .andExpect(jsonPath("$.cursos.length()").value(2))
                .andReturn().getResponse().getContentAsString();
        long rutaId = idDe(primera, "$.ruta.id");
        List<Integer> unoIds = JsonPath.read(primera, "$.cursos[?(@.curso.titulo == 'Curso " + uno + "')].curso.id");
        long unoId = unoIds.getFirst();
        marcar(JsonPath.read(consultarCurso(unoId), "$.lecciones[0].id"), true);
        String meta = LocalDate.now().plusDays(30).toString();
        enviar(put("/api/v1/rutas/" + rutaId), "{\"nombre\": \"Ruta importada " + sufijo + "\", \"meta\": \"" + meta + "\"}");

        archivos.put(pendiente + "/curso.md", PaqueteDePrueba.curso(pendiente, "1.0", dos));
        archivos.put(pendiente + "/lecciones/01-c.md", PaqueteDePrueba.leccion("c", "C", ""));
        importar(PaqueteDePrueba.zip(archivos)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.rutaNueva").value(false))
                .andExpect(jsonPath("$.ruta.id").value((int) rutaId))
                .andExpect(jsonPath("$.ruta.cursos").value(3))
                .andExpect(jsonPath("$.cursos[?(@.cambios.cursoNuevo == true)]", hasSize(1)))
                .andExpect(jsonPath("$.cursos[?(@.cambios.avanceConservado == 1)]", hasSize(1)));
        mvc.perform(get("/api/v1/rutas/" + rutaId).with(jwt()))
                .andExpect(jsonPath("$.meta.meta").value(meta))
                .andExpect(jsonPath("$.nodos.length()").value(3));
    }

    private byte[] paquete(String id, String version, String previos, String... lecciones) {
        Map<String, String> archivos = new LinkedHashMap<>();
        archivos.put("curso.md", PaqueteDePrueba.curso(id, version, previos));
        for (int indice = 0; indice < lecciones.length; indice++) {
            archivos.put("lecciones/%02d-%s.md".formatted(indice + 1, lecciones[indice]),
                    PaqueteDePrueba.leccion(lecciones[indice], "Lección " + lecciones[indice], PaqueteDePrueba.REPASO_COMPLETO));
        }
        return PaqueteDePrueba.zip(archivos);
    }

    private ResultActions importar(byte[] zip) throws Exception {
        return mvc.perform(multipart("/api/v1/cursos/importar")
                .file(new MockMultipartFile("archivo", "curso.zip", "application/zip", zip))
                .with(jwt()));
    }

    private ResultActions marcar(Integer leccionId, boolean completada) throws Exception {
        return mvc.perform(conJson(put("/api/v1/lecciones/" + leccionId + "/completada"), "{\"completada\": " + completada + "}"))
                .andExpect(status().isOk());
    }

    private String consultarCurso(long cursoId) throws Exception {
        return mvc.perform(get("/api/v1/cursos/" + cursoId).with(jwt())).andReturn().getResponse().getContentAsString();
    }

    private String enviar(MockHttpServletRequestBuilder solicitud, String cuerpo) throws Exception {
        return mvc.perform(conJson(solicitud, cuerpo))
                .andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString();
    }

    private static MockHttpServletRequestBuilder conJson(MockHttpServletRequestBuilder solicitud, String cuerpo) {
        return solicitud.with(jwt()).contentType(MediaType.APPLICATION_JSON).content(cuerpo);
    }

    private static long idDe(String json, String ruta) {
        return ((Number) JsonPath.read(json, ruta)).longValue();
    }
}
