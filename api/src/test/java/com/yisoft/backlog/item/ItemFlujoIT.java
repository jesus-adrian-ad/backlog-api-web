package com.yisoft.backlog.item;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.yisoft.backlog.soporte.PruebaIntegracion;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Flujo de backlog de punta a punta: espacio, proyecto, ítem, cambios de estado con justificación,
 * bitácora, búsqueda y archivado.
 */
class ItemFlujoIT extends PruebaIntegracion {

    @Autowired
    private MockMvc mvc;

    private long proyectoId;

    @BeforeEach
    void crearProyecto() throws Exception {
        String sufijo = UUID.randomUUID().toString().substring(0, 8);
        long espacioId = id(enviar(post("/api/v1/espacios"),
                "{\"nombre\": \"Espacio " + sufijo + "\", \"color\": \"#1B4965\"}"));
        proyectoId = id(enviar(post("/api/v1/espacios/" + espacioId + "/proyectos"),
                "{\"nombre\": \"Proyecto " + sufijo + "\"}"));
    }

    @Test
    void itemNuevoIniciaEnBacklog() throws Exception {
        mvc.perform(conJson(post("/api/v1/proyectos/" + proyectoId + "/items"),
                        "{\"titulo\": \"Nuevo\", \"tipo\": \"BUG\", \"prioridad\": \"ALTA\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("BACKLOG"));
    }

    @Test
    void regresarSinJustificacionResponde422YConJustificacionQuedaEnLaBitacora() throws Exception {
        long itemId = crearItem("Regresable");
        cambiarEstado(itemId, "{\"estado\": \"HECHO\"}").andExpect(status().isOk());

        cambiarEstado(itemId, "{\"estado\": \"BACKLOG\"}").andExpect(status().isUnprocessableContent());
        cambiarEstado(itemId, "{\"estado\": \"BACKLOG\", \"justificacion\": \"QA lo rechazó\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("BACKLOG"));

        mvc.perform(get("/api/v1/items/" + itemId + "/comentarios").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].tipo").value("CAMBIO_ESTADO"))
                .andExpect(jsonPath("$[0].estadoAnterior").value("HECHO"))
                .andExpect(jsonPath("$[0].texto").value("QA lo rechazó"));
    }

    @Test
    void pasarAHechoRegistraLaFechaYRegresarLaQuita() throws Exception {
        long itemId = crearItem("Terminable");

        cambiarEstado(itemId, "{\"estado\": \"HECHO\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hechoEn").isNotEmpty());
        cambiarEstado(itemId, "{\"estado\": \"EN_PROGRESO\", \"justificacion\": \"Faltó un caso\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hechoEn").isEmpty());
    }

    @Test
    void hechasRecientesSeFiltranPorFechaYSeOrdenanDeLaMasNuevaALaMasVieja() throws Exception {
        long primera = crearItem("Primera hecha");
        long segunda = crearItem("Segunda hecha");
        crearItem("Pendiente");
        cambiarEstado(primera, "{\"estado\": \"HECHO\"}").andExpect(status().isOk());
        cambiarEstado(segunda, "{\"estado\": \"HECHO\"}").andExpect(status().isOk());

        mvc.perform(get("/api/v1/items").param("proyectoId", String.valueOf(proyectoId))
                        .param("estado", "HECHO").param("orden", "TERMINADO")
                        .param("hechoDesde", LocalDate.now().minusDays(7).toString()).with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido[*].id").value(contains((int) segunda, (int) primera)));
        mvc.perform(get("/api/v1/items").param("proyectoId", String.valueOf(proyectoId))
                        .param("hechoDesde", LocalDate.now().plusDays(2).toString()).with(jwt()))
                .andExpect(jsonPath("$.totalElementos").value(0));
        mvc.perform(get("/api/v1/items").param("proyectoId", String.valueOf(proyectoId))
                        .param("estado", "BACKLOG", "EN_PROGRESO", "BLOQUEADO").with(jwt()))
                .andExpect(jsonPath("$.totalElementos").value(1));
    }

    @Test
    void avanceSeCalculaDelChecklistSeAjustaAManoYEnHechoVale100() throws Exception {
        long itemId = crearItem("Con avance");
        long punto = id(enviar(post("/api/v1/items/" + itemId + "/checklist"), "{\"texto\": \"Paso 1\"}"));
        enviar(post("/api/v1/items/" + itemId + "/checklist"), "{\"texto\": \"Paso 2\"}");
        enviar(post("/api/v1/items/" + itemId + "/checklist"), "{\"texto\": \"Paso 3\"}");
        mvc.perform(conJson(patch("/api/v1/items/" + itemId + "/checklist/" + punto), "{\"hecho\": true}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/items/" + itemId).with(jwt()))
                .andExpect(jsonPath("$.avance").value(33))
                .andExpect(jsonPath("$.avanceAjustado").value(false));
        mvc.perform(conJson(put("/api/v1/items/" + itemId + "/avance"), "{\"manual\": 7}"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(conJson(put("/api/v1/items/" + itemId + "/avance"), "{\"manual\": 70}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avance").value(70))
                .andExpect(jsonPath("$.avanceAjustado").value(true))
                .andExpect(jsonPath("$.avanceChecklist").value(33));
        cambiarEstado(itemId, "{\"estado\": \"HECHO\"}").andExpect(jsonPath("$.avance").value(100));
        cambiarEstado(itemId, "{\"estado\": \"EN_PROGRESO\", \"justificacion\": \"Faltó algo\"}")
                .andExpect(jsonPath("$.avance").value(70));
        mvc.perform(conJson(put("/api/v1/items/" + itemId + "/avance"), "{\"manual\": null}"))
                .andExpect(jsonPath("$.avance").value(33));
    }

    @Test
    void dashboardPromediaElAvancePorProyectoContandoHechosComo100() throws Exception {
        long hecho = crearItem("Terminado");
        long pendiente = crearItem("A medias");
        cambiarEstado(hecho, "{\"estado\": \"HECHO\"}").andExpect(status().isOk());
        mvc.perform(conJson(put("/api/v1/items/" + pendiente + "/avance"), "{\"manual\": 50}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/dashboard").with(jwt()))
                .andExpect(jsonPath("$.proyectos[?(@.id == " + proyectoId + ")].avance").value(contains(75)))
                .andExpect(jsonPath("$.proyectos[?(@.id == " + proyectoId + ")].hechos").value(contains(1)));
    }

    @Test
    void bloquearExigeMotivoYLaBusquedaLoDevuelve() throws Exception {
        long itemId = crearItem("Bloqueable");

        cambiarEstado(itemId, "{\"estado\": \"BLOQUEADO\", \"justificacion\": \" \"}")
                .andExpect(status().isUnprocessableContent());
        cambiarEstado(itemId, "{\"estado\": \"BLOQUEADO\", \"justificacion\": \"Sin accesos\"}")
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/items").param("proyectoId", String.valueOf(proyectoId))
                        .param("estado", "BLOQUEADO").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.contenido[0].motivoEstado").value("Sin accesos"));
    }

    @Test
    void stopperQuedaRegistradoComoTal() throws Exception {
        long itemId = crearItem("Con stopper");

        mvc.perform(conJson(post("/api/v1/items/" + itemId + "/comentarios"),
                        "{\"texto\": \"Falta el respaldo\", \"stopper\": true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("STOPPER"));
    }

    @Test
    void checklistSeAgregaMarcaYCuenta() throws Exception {
        long itemId = crearItem("Con checklist");
        long puntoId = id(enviar(post("/api/v1/items/" + itemId + "/checklist"), "{\"texto\": \"Paso 1\"}"));
        enviar(post("/api/v1/items/" + itemId + "/checklist"), "{\"texto\": \"Paso 2\"}");

        mvc.perform(conJson(patch("/api/v1/items/" + itemId + "/checklist/" + puntoId), "{\"hecho\": true}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/items").param("proyectoId", String.valueOf(proyectoId)).with(jwt()))
                .andExpect(jsonPath("$.contenido[0].checklistHechos").value(1))
                .andExpect(jsonPath("$.contenido[0].checklistTotal").value(2));
    }

    @Test
    void archivarOcultaDeLaBusquedaSalvoQueSePidan() throws Exception {
        long visible = crearItem("Visible");
        long archivado = crearItem("Archivado");
        mvc.perform(delete("/api/v1/items/" + archivado).with(jwt())).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/items").param("proyectoId", String.valueOf(proyectoId)).with(jwt()))
                .andExpect(jsonPath("$.contenido[*].id").value(contains((int) visible)));
        mvc.perform(get("/api/v1/items").param("proyectoId", String.valueOf(proyectoId))
                        .param("incluirArchivados", "true").with(jwt()))
                .andExpect(jsonPath("$.totalElementos").value(2));
    }

    @Test
    void noSePuedenCrearItemsEnUnProyectoArchivado() throws Exception {
        mvc.perform(delete("/api/v1/proyectos/" + proyectoId).with(jwt())).andExpect(status().isNoContent());

        mvc.perform(conJson(post("/api/v1/proyectos/" + proyectoId + "/items"),
                        "{\"titulo\": \"Tarde\", \"tipo\": \"TAREA\", \"prioridad\": \"BAJA\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void dashboardIncluyeLosBloqueadosConSuMotivo() throws Exception {
        long itemId = crearItem("Para dashboard");
        cambiarEstado(itemId, "{\"estado\": \"BLOQUEADO\", \"justificacion\": \"Esperando al cliente\"}")
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/dashboard").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totales.bloqueados").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.bloqueados[?(@.id == " + itemId + ")].motivoEstado")
                        .value(contains("Esperando al cliente")));
    }

    private long crearItem(String titulo) throws Exception {
        return id(enviar(post("/api/v1/proyectos/" + proyectoId + "/items"),
                "{\"titulo\": \"" + titulo + "\", \"tipo\": \"TAREA\", \"prioridad\": \"MEDIA\"}"));
    }

    private ResultActions cambiarEstado(long itemId, String cuerpo)
            throws Exception {
        return mvc.perform(conJson(patch("/api/v1/items/" + itemId + "/estado"), cuerpo));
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
