package com.yisoft.backlog.reunion;

import static org.hamcrest.Matchers.contains;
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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Reuniones de punta a punta: plantilla por tipo, daily y weekly sin duplicados, puntos con sangría y estado,
 * validaciones, búsqueda por tipo y texto, y eliminación en cascada.
 */
class ReunionIT extends PruebaIntegracion {

    @Autowired
    private MockMvc mvc;

    @Test
    void dailyNacePlantillaConTituloPorDefectoYNoSeDuplicaElMismoDia() throws Exception {
        mvc.perform(conJson(post("/api/v1/reuniones"), "{\"tipo\": \"DAILY\", \"fecha\": \"2031-03-10\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo").value("Daily · lun 10 mar"))
                .andExpect(jsonPath("$.nombreTipo").value("Daily"))
                .andExpect(jsonPath("$.secciones[*].nombre").value(contains("Ayer", "Hoy", "Bloqueos")))
                .andExpect(jsonPath("$.total").value(0));

        String repetida = mvc.perform(conJson(post("/api/v1/reuniones"), "{\"tipo\": \"DAILY\", \"fecha\": \"2031-03-10\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String otroDia = enviar(post("/api/v1/reuniones"), "{\"tipo\": \"DAILY\", \"fecha\": \"2031-03-11\"}");

        org.assertj.core.api.Assertions.assertThat(id(repetida)).isNotEqualTo(id(otroDia));
    }

    @Test
    void weeklyNoSeDuplicaEnLaMismaSemanaIsoPeroSiEnOtra() throws Exception {
        String lunes = enviar(post("/api/v1/reuniones"), "{\"tipo\": \"WEEKLY\", \"fecha\": \"2032-05-03\"}");
        mvc.perform(conJson(post("/api/v1/reuniones"), "{\"tipo\": \"WEEKLY\", \"fecha\": \"2032-05-09\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) id(lunes)))
                .andExpect(jsonPath("$.secciones[*].nombre").value(contains("Logros", "Pendientes", "Acuerdos")));
        mvc.perform(conJson(post("/api/v1/reuniones"), "{\"tipo\": \"WEEKLY\", \"fecha\": \"2032-05-10\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void puntualesYUnoAUnoPermitenVariasEnElMismoDiaYTituloPropio() throws Exception {
        String primera = enviar(post("/api/v1/reuniones"),
                "{\"tipo\": \"PUNTUAL\", \"fecha\": \"2033-07-04\", \"titulo\": \"  Diseño de pagos  \"}");
        String segunda = enviar(post("/api/v1/reuniones"), "{\"tipo\": \"PUNTUAL\", \"fecha\": \"2033-07-04\"}");
        mvc.perform(get("/api/v1/reuniones/" + id(primera)).with(jwt()))
                .andExpect(jsonPath("$.titulo").value("Diseño de pagos"));
        mvc.perform(get("/api/v1/reuniones/" + id(segunda)).with(jwt()))
                .andExpect(jsonPath("$.titulo").value("Reunión puntual · 4 jul"))
                .andExpect(jsonPath("$.secciones[*].nombre").value(contains("Asistentes", "Temas", "Acuerdos")));
        String unoAUno = enviar(post("/api/v1/reuniones"), "{\"tipo\": \"UNO_A_UNO\", \"fecha\": \"2033-07-04\"}");
        mvc.perform(get("/api/v1/reuniones/" + id(unoAUno)).with(jwt()))
                .andExpect(jsonPath("$.secciones[*].nombre").value(contains("Temas", "Acciones", "Para la próxima")));
    }

    @Test
    void puntosSeAgreganEnOrdenSeMarcanSeSangranYSeEliminan() throws Exception {
        long reunion = id(enviar(post("/api/v1/reuniones"), "{\"tipo\": \"DAILY\", \"fecha\": \"2034-01-16\"}"));
        String base = "/api/v1/reuniones/" + reunion;

        enviar(post(base + "/puntos"), "{\"seccion\": \"Hoy\", \"texto\": \"Primero\"}");
        enviar(post(base + "/puntos"), "{\"seccion\": \"Hoy\", \"texto\": \"  Segundo  \", \"nivel\": 1}");
        String completa = enviar(post(base + "/puntos"), "{\"seccion\": \"Bloqueos\", \"texto\": \"Accesos\"}");

        long primero = ((Number) JsonPath.read(completa, "$.secciones[1].puntos[0].id")).longValue();
        mvc.perform(get(base).with(jwt()))
                .andExpect(jsonPath("$.secciones[1].puntos[*].texto").value(contains("Primero", "Segundo")))
                .andExpect(jsonPath("$.secciones[1].puntos[1].nivel").value(1))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.hechos").value(0));

        mvc.perform(conJson(patch(base + "/puntos/" + primero), "{\"hecho\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hechos").value(1))
                .andExpect(jsonPath("$.secciones[1].puntos[0].hecho").value(true))
                .andExpect(jsonPath("$.secciones[1].puntos[0].texto").value("Primero"));
        mvc.perform(conJson(patch(base + "/puntos/" + primero), "{\"texto\": \"Primero editado\", \"nivel\": 2}"))
                .andExpect(jsonPath("$.secciones[1].puntos[0].texto").value("Primero editado"))
                .andExpect(jsonPath("$.secciones[1].puntos[0].nivel").value(2))
                .andExpect(jsonPath("$.secciones[1].puntos[0].hecho").value(true));

        mvc.perform(delete(base + "/puntos/" + primero).with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.secciones[1].puntos", hasSize(1)));
        mvc.perform(delete(base + "/puntos/" + primero).with(jwt())).andExpect(status().isNotFound());
    }

    @Test
    void validacionesDePuntosYTipos() throws Exception {
        long reunion = id(enviar(post("/api/v1/reuniones"), "{\"tipo\": \"DAILY\", \"fecha\": \"2035-02-12\"}"));
        String base = "/api/v1/reuniones/" + reunion + "/puntos";

        mvc.perform(conJson(post(base), "{\"seccion\": \"Logros\", \"texto\": \"No es de un daily\"}"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(conJson(post(base), "{\"seccion\": \"Hoy\", \"texto\": \"   \"}")).andExpect(status().isBadRequest());
        mvc.perform(conJson(post(base), "{\"seccion\": \"Hoy\", \"texto\": \"x\", \"nivel\": 3}"))
                .andExpect(status().isBadRequest());
        mvc.perform(conJson(post("/api/v1/reuniones"), "{\"tipo\": \"OTRO\"}")).andExpect(status().isBadRequest());
        mvc.perform(conJson(post("/api/v1/reuniones"), "{}")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/reuniones/999999999").with(jwt())).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/reuniones")).andExpect(status().isUnauthorized());

        String punto = enviar(post(base), "{\"seccion\": \"Hoy\", \"texto\": \"ok\"}");
        long id = ((Number) JsonPath.read(punto, "$.secciones[1].puntos[0].id")).longValue();
        mvc.perform(conJson(patch(base + "/" + id), "{\"texto\": \"   \"}")).andExpect(status().isUnprocessableContent());
    }

    @Test
    void listadoFiltraPorTipoYTextoConAvanceYEliminaEnCascada() throws Exception {
        long daily = id(enviar(post("/api/v1/reuniones"), "{\"tipo\": \"DAILY\", \"fecha\": \"2036-09-01\"}"));
        long weekly = id(enviar(post("/api/v1/reuniones"), "{\"tipo\": \"WEEKLY\", \"fecha\": \"2036-09-01\"}"));
        String clave = "zzcorrelacion";
        enviar(post("/api/v1/reuniones/" + daily + "/puntos"), "{\"seccion\": \"Hoy\", \"texto\": \"Revisar " + clave + "\"}");
        String conPunto = enviar(post("/api/v1/reuniones/" + daily + "/puntos"), "{\"seccion\": \"Hoy\", \"texto\": \"Otro\"}");
        long marcado = ((Number) JsonPath.read(conPunto, "$.secciones[1].puntos[1].id")).longValue();
        enviar(patch("/api/v1/reuniones/" + daily + "/puntos/" + marcado), "{\"hecho\": true}");

        mvc.perform(get("/api/v1/reuniones").param("q", clave.toUpperCase()).with(jwt()))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value((int) daily))
                .andExpect(jsonPath("$[0].total").value(2))
                .andExpect(jsonPath("$[0].hechos").value(1));
        mvc.perform(get("/api/v1/reuniones").param("tipo", "WEEKLY").param("q", "semana").with(jwt()))
                .andExpect(jsonPath("$[?(@.id == " + weekly + ")]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.tipo != 'WEEKLY')]", hasSize(0)));

        mvc.perform(put("/api/v1/reuniones/" + daily).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\": \"Daily renombrado\", \"fecha\": \"2036-09-02\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Daily renombrado"))
                .andExpect(jsonPath("$.fecha").value("2036-09-02"));

        mvc.perform(delete("/api/v1/reuniones/" + daily).with(jwt())).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/reuniones/" + daily).with(jwt())).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/reuniones").param("q", clave).with(jwt())).andExpect(jsonPath("$", hasSize(0)));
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
