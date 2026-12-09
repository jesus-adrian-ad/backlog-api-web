package com.yisoft.backlog.nota;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.yisoft.backlog.soporte.PruebaIntegracion;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Módulo de notas de punta a punta: carpetas anidadas sin ciclos, búsqueda, fijadas, vínculo con ítems,
 * exportación a .zip, importación de .md y eliminación en cascada.
 */
class NotaIT extends PruebaIntegracion {

    @Autowired
    private MockMvc mvc;

    private long raiz;
    private String sufijo;

    @BeforeEach
    void crearRaiz() throws Exception {
        sufijo = UUID.randomUUID().toString().substring(0, 8);
        raiz = id(enviar(post("/api/v1/carpetas"), "{\"nombre\": \"Raíz " + sufijo + "\"}"));
    }

    @Test
    void carpetaNoSePuedeMoverDentroDeSuSubarbolNiRepetirNombre() throws Exception {
        long hija = carpeta("Hija", raiz);
        long nieta = carpeta("Nieta", hija);

        mvc.perform(conJson(put("/api/v1/carpetas/" + hija), "{\"nombre\": \"Hija\", \"padreId\": " + nieta + "}"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(conJson(post("/api/v1/carpetas"), "{\"nombre\": \"hija\", \"padreId\": " + raiz + "}"))
                .andExpect(status().isConflict());
        mvc.perform(conJson(put("/api/v1/carpetas/" + nieta), "{\"nombre\": \"Nieta\", \"padreId\": " + raiz + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.padreId").value((int) raiz));
    }

    @Test
    void busquedaIncluyeSubcarpetasTextoYFijadasPrimero() throws Exception {
        long hija = carpeta("Decisiones", raiz);
        long primera = nota("Paginación", "Usar OFFSET y FETCH FIRST", raiz);
        long segunda = nota("DTOs", "MapStruct con política ERROR", hija);
        mvc.perform(conJson(patch("/api/v1/notas/" + primera + "/fijada"), "{\"fijada\": true}"))
                .andExpect(jsonPath("$.fijada").value(true));

        mvc.perform(get("/api/v1/notas").param("carpetaId", String.valueOf(raiz)).with(jwt()))
                .andExpect(jsonPath("$.contenido[*].id").value(contains((int) primera, (int) segunda)));
        mvc.perform(get("/api/v1/notas").param("carpetaId", String.valueOf(raiz))
                        .param("incluirSubcarpetas", "false").with(jwt()))
                .andExpect(jsonPath("$.totalElementos").value(1));
        mvc.perform(get("/api/v1/notas").param("carpetaId", String.valueOf(raiz)).param("q", "mapstruct").with(jwt()))
                .andExpect(jsonPath("$.contenido[*].id").value(contains((int) segunda)))
                .andExpect(jsonPath("$.contenido[0].extracto").value("MapStruct con política ERROR"));
    }

    @Test
    void notaVinculadaAUnItemSeEncuentraDesdeElItem() throws Exception {
        long espacio = id(enviar(post("/api/v1/espacios"), "{\"nombre\": \"E " + sufijo + "\", \"color\": \"#1B4965\"}"));
        long proyecto = id(enviar(post("/api/v1/espacios/" + espacio + "/proyectos"), "{\"nombre\": \"P\"}"));
        long item = id(enviar(post("/api/v1/proyectos/" + proyecto + "/items"),
                "{\"titulo\": \"Ítem\", \"tipo\": \"TAREA\", \"prioridad\": \"MEDIA\"}"));

        mvc.perform(conJson(post("/api/v1/notas"),
                        "{\"titulo\": \"Ambos\", \"contenido\": \"\", \"proyectoId\": " + proyecto + ", \"itemId\": " + item + "}"))
                .andExpect(status().isUnprocessableContent());
        long nota = id(enviar(post("/api/v1/notas"),
                "{\"titulo\": \"Del ítem\", \"contenido\": \"# Del ítem\", \"carpetaId\": " + raiz + ", \"itemId\": " + item + "}"));

        mvc.perform(get("/api/v1/notas").param("itemId", String.valueOf(item)).with(jwt()))
                .andExpect(jsonPath("$.contenido[*].id").value(contains((int) nota)))
                .andExpect(jsonPath("$.contenido[0].vinculo.tipo").value("ITEM"))
                .andExpect(jsonPath("$.contenido[0].vinculo.contexto").value("E " + sufijo + " · P"));
    }

    @Test
    void exportarCarpetaGeneraZipConRutasYNombresUnicos() throws Exception {
        long hija = carpeta("Sub/carpeta", raiz);
        nota("Idea", "uno", raiz);
        nota("Idea", "dos", raiz);
        nota("Otra", "tres", hija);

        byte[] zip = mvc.perform(get("/api/v1/notas/exportar").param("carpetaId", String.valueOf(raiz)).with(jwt()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/zip"))
                .andReturn().getResponse().getContentAsByteArray();

        String carpetaRaiz = "Raíz " + sufijo + "/";
        assertThat(entradas(zip)).containsExactlyInAnyOrder(carpetaRaiz + "Idea.md", carpetaRaiz + "Idea (2).md",
                carpetaRaiz + "Sub-carpeta/Otra.md");
    }

    @Test
    void importarMdTomaElTituloDelEncabezadoYRechazaOtrosFormatos() throws Exception {
        MockMultipartFile conTitulo = new MockMultipartFile("archivos", "x.md", "text/markdown",
                "# Plan de pruebas\n\nDetalle".getBytes(StandardCharsets.UTF_8));
        MockMultipartFile sinTitulo = new MockMultipartFile("archivos", "Ideas sueltas.md", "text/markdown",
                "- una\n- dos".getBytes(StandardCharsets.UTF_8));

        mvc.perform(multipart("/api/v1/notas/importar").file(conTitulo).file(sinTitulo)
                        .param("carpetaId", String.valueOf(raiz)).with(jwt()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[*].titulo").value(containsInAnyOrder("Plan de pruebas", "Ideas sueltas")));
        mvc.perform(multipart("/api/v1/notas/importar")
                        .file(new MockMultipartFile("archivos", "foto.png", "image/png", new byte[] {1, 2}))
                        .with(jwt()))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void eliminarCarpetaEliminaSubcarpetasYNotas() throws Exception {
        long hija = carpeta("Temporal", raiz);
        long nota = nota("Se va", "", hija);

        mvc.perform(delete("/api/v1/carpetas/" + raiz).with(jwt())).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/notas/" + nota).with(jwt())).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/carpetas").with(jwt()))
                .andExpect(jsonPath("$[?(@.id == " + hija + ")]").isEmpty());
    }

    private long carpeta(String nombre, long padre) throws Exception {
        return id(enviar(post("/api/v1/carpetas"), "{\"nombre\": \"" + nombre + "\", \"padreId\": " + padre + "}"));
    }

    private long nota(String titulo, String contenido, long carpeta) throws Exception {
        return id(enviar(post("/api/v1/notas"),
                "{\"titulo\": \"" + titulo + "\", \"contenido\": \"" + contenido + "\", \"carpetaId\": " + carpeta + "}"));
    }

    private static List<String> entradas(byte[] zip) throws Exception {
        List<String> nombres = new ArrayList<>();
        try (ZipInputStream entrada = new ZipInputStream(new ByteArrayInputStream(zip), StandardCharsets.UTF_8)) {
            for (ZipEntry actual = entrada.getNextEntry(); actual != null; actual = entrada.getNextEntry()) {
                nombres.add(actual.getName());
            }
        }
        return nombres;
    }

    private String enviar(MockHttpServletRequestBuilder solicitud, String cuerpo) throws Exception {
        return mvc.perform(conJson(solicitud, cuerpo))
                .andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString();
    }

    private static MockHttpServletRequestBuilder conJson(MockHttpServletRequestBuilder solicitud, String cuerpo) {
        return solicitud.with(jwt()).contentType(MediaType.APPLICATION_JSON).content(cuerpo);
    }

    private static long id(String json) {
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }
}
