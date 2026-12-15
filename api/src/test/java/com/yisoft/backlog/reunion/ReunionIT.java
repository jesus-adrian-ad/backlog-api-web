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
 * Reuniones de punta a punta: daily y weekly sin duplicados, bloques por proyecto del backlog con sus secciones,
 * puntos con sangría y estado, validaciones, búsqueda por tipo y texto, y eliminación en cascada.
 */
class ReunionIT extends PruebaIntegracion {

    @Autowired
    private MockMvc mvc;

    @Test
    void dailyNaceSinBloquesConTituloPorDefectoYNoSeDuplicaElMismoDia() throws Exception {
        mvc.perform(conJson(post("/api/v1/reuniones"), "{\"tipo\": \"DAILY\", \"fecha\": \"2031-03-10\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo").value("Daily · lun 10 mar"))
                .andExpect(jsonPath("$.nombreTipo").value("Daily"))
                .andExpect(jsonPath("$.bloques", hasSize(0)))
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
                .andExpect(jsonPath("$.id").value((int) id(lunes)));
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
                .andExpect(jsonPath("$.titulo").value("Reunión puntual · 4 jul"));
        String unoAUno = enviar(post("/api/v1/reuniones"), "{\"tipo\": \"UNO_A_UNO\", \"fecha\": \"2033-07-04\"}");
        mvc.perform(get("/api/v1/reuniones/" + id(unoAUno)).with(jwt()))
                .andExpect(jsonPath("$.nombreTipo").value("1 a 1"));
    }

    @Test
    void proyectosSeAgreganUnaVezConSusCuatroSeccionesYAlQuitarseSeVanSusPuntos() throws Exception {
        long reunion = id(enviar(post("/api/v1/reuniones"), "{\"tipo\": \"WEEKLY\", \"fecha\": \"2037-04-06\"}"));
        long alfa = crearProyecto("Alfa");
        long beta = crearProyecto("Beta");
        String base = "/api/v1/reuniones/" + reunion;

        enviar(post(base + "/proyectos"), "{\"proyectoId\": " + alfa + "}");
        enviar(post(base + "/proyectos"), "{\"proyectoId\": " + alfa + "}");
        enviar(post(base + "/proyectos"), "{\"proyectoId\": " + beta + "}");

        mvc.perform(get(base).with(jwt()))
                .andExpect(jsonPath("$.bloques", hasSize(2)))
                .andExpect(jsonPath("$.bloques[0].proyecto").value("Alfa"))
                .andExpect(jsonPath("$.bloques[0].espacio").value(org.hamcrest.Matchers.startsWith("Espacio ")))
                .andExpect(jsonPath("$.bloques[1].proyecto").value("Beta"))
                .andExpect(jsonPath("$.bloques[0].secciones[*].nombre")
                        .value(contains("Logros", "Acuerdos", "Pendientes", "Bloqueos")));

        enviar(post(base + "/puntos"), "{\"proyectoId\": " + alfa + ", \"seccion\": \"Logros\", \"texto\": \"Primero\"}");
        enviar(post(base + "/puntos"),
                "{\"proyectoId\": " + alfa + ", \"seccion\": \"Logros\", \"texto\": \"  Segundo  \", \"nivel\": 1}");
        enviar(post(base + "/puntos"), "{\"proyectoId\": " + alfa + ", \"seccion\": \"Pendientes\", \"texto\": \"Cobrar\"}");
        String completa = enviar(post(base + "/puntos"),
                "{\"proyectoId\": " + beta + ", \"seccion\": \"Bloqueos\", \"texto\": \"Accesos\"}");

        long primero = ((Number) JsonPath.read(completa, "$.bloques[0].secciones[0].puntos[0].id")).longValue();
        mvc.perform(get(base).with(jwt()))
                .andExpect(jsonPath("$.bloques[0].secciones[0].puntos[*].texto").value(contains("Primero", "Segundo")))
                .andExpect(jsonPath("$.bloques[0].secciones[0].puntos[1].nivel").value(1))
                .andExpect(jsonPath("$.bloques[1].secciones[3].puntos[0].texto").value("Accesos"))
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.hechos").value(0));

        mvc.perform(conJson(patch(base + "/puntos/" + primero), "{\"hecho\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hechos").value(1))
                .andExpect(jsonPath("$.bloques[0].secciones[0].puntos[0].hecho").value(true));
        mvc.perform(conJson(patch(base + "/puntos/" + primero), "{\"texto\": \"Primero editado\", \"nivel\": 2}"))
                .andExpect(jsonPath("$.bloques[0].secciones[0].puntos[0].texto").value("Primero editado"))
                .andExpect(jsonPath("$.bloques[0].secciones[0].puntos[0].nivel").value(2))
                .andExpect(jsonPath("$.bloques[0].secciones[0].puntos[0].hecho").value(true));

        mvc.perform(delete(base + "/puntos/" + primero).with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.bloques[0].secciones[0].puntos", hasSize(1)));
        mvc.perform(delete(base + "/puntos/" + primero).with(jwt())).andExpect(status().isNotFound());

        mvc.perform(delete(base + "/proyectos/" + alfa).with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bloques", hasSize(1)))
                .andExpect(jsonPath("$.bloques[0].proyecto").value("Beta"))
                .andExpect(jsonPath("$.total").value(1));
        mvc.perform(delete(base + "/proyectos/" + alfa).with(jwt())).andExpect(status().isNotFound());
    }

    @Test
    void validacionesDeProyectosPuntosYTipos() throws Exception {
        long reunion = id(enviar(post("/api/v1/reuniones"), "{\"tipo\": \"DAILY\", \"fecha\": \"2035-02-12\"}"));
        long proyecto = crearProyecto("Gamma");
        String base = "/api/v1/reuniones/" + reunion;
        enviar(post(base + "/proyectos"), "{\"proyectoId\": " + proyecto + "}");
        String puntos = base + "/puntos";
        String alta = "{\"proyectoId\": " + proyecto + ", ";

        mvc.perform(conJson(post(puntos), alta + "\"seccion\": \"Ayer\", \"texto\": \"No existe\"}"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(conJson(post(puntos), "{\"proyectoId\": 999999999, \"seccion\": \"Logros\", \"texto\": \"x\"}"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(conJson(post(puntos), alta + "\"seccion\": \"Logros\", \"texto\": \"   \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(conJson(post(puntos), alta + "\"seccion\": \"Logros\", \"texto\": \"x\", \"nivel\": 3}"))
                .andExpect(status().isBadRequest());
        mvc.perform(conJson(post(base + "/proyectos"), "{\"proyectoId\": 999999999}")).andExpect(status().isNotFound());
        mvc.perform(conJson(post(base + "/proyectos"), "{}")).andExpect(status().isBadRequest());
        mvc.perform(conJson(post("/api/v1/reuniones"), "{\"tipo\": \"OTRO\"}")).andExpect(status().isBadRequest());
        mvc.perform(conJson(post("/api/v1/reuniones"), "{}")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/reuniones/999999999").with(jwt())).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/reuniones")).andExpect(status().isUnauthorized());

        String punto = enviar(post(puntos), alta + "\"seccion\": \"Logros\", \"texto\": \"ok\"}");
        long id = ((Number) JsonPath.read(punto, "$.bloques[0].secciones[0].puntos[0].id")).longValue();
        mvc.perform(conJson(patch(puntos + "/" + id), "{\"texto\": \"   \"}")).andExpect(status().isUnprocessableContent());
    }

    @Test
    void listadoFiltraPorTipoYTextoConAvanceYEliminaEnCascada() throws Exception {
        long daily = id(enviar(post("/api/v1/reuniones"), "{\"tipo\": \"DAILY\", \"fecha\": \"2036-09-01\"}"));
        long weekly = id(enviar(post("/api/v1/reuniones"), "{\"tipo\": \"WEEKLY\", \"fecha\": \"2036-09-01\"}"));
        long proyecto = crearProyecto("Delta");
        String base = "/api/v1/reuniones/" + daily;
        enviar(post(base + "/proyectos"), "{\"proyectoId\": " + proyecto + "}");
        String clave = "zzcorrelacion";
        String alta = "{\"proyectoId\": " + proyecto + ", \"seccion\": \"Pendientes\", \"texto\": ";
        enviar(post(base + "/puntos"), alta + "\"Revisar " + clave + "\"}");
        String conPunto = enviar(post(base + "/puntos"), alta + "\"Otro\"}");
        long marcado = ((Number) JsonPath.read(conPunto, "$.bloques[0].secciones[2].puntos[1].id")).longValue();
        enviar(patch(base + "/puntos/" + marcado), "{\"hecho\": true}");

        mvc.perform(get("/api/v1/reuniones").param("q", clave.toUpperCase()).with(jwt()))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value((int) daily))
                .andExpect(jsonPath("$[0].total").value(2))
                .andExpect(jsonPath("$[0].hechos").value(1));
        mvc.perform(get("/api/v1/reuniones").param("tipo", "WEEKLY").param("q", "semana").with(jwt()))
                .andExpect(jsonPath("$[?(@.id == " + weekly + ")]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.tipo != 'WEEKLY')]", hasSize(0)));

        mvc.perform(put(base).with(jwt()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\": \"Daily renombrado\", \"fecha\": \"2036-09-02\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Daily renombrado"))
                .andExpect(jsonPath("$.fecha").value("2036-09-02"));

        mvc.perform(delete(base).with(jwt())).andExpect(status().isNoContent());
        mvc.perform(get(base).with(jwt())).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/reuniones").param("q", clave).with(jwt())).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void traerPendientesCopiaLoAbiertoCierraElOriginalYEncadenaSemanaTrasSemana() throws Exception {
        long proyecto = crearProyecto("Epsilon");
        String semana1 = enviar(post("/api/v1/reuniones"), "{\"tipo\": \"WEEKLY\", \"fecha\": \"2038-06-07\"}");
        String base1 = "/api/v1/reuniones/" + id(semana1);
        enviar(post(base1 + "/proyectos"), "{\"proyectoId\": " + proyecto + "}");
        String alta = "{\"proyectoId\": " + proyecto + ", ";
        enviar(post(base1 + "/puntos"), alta + "\"seccion\": \"Pendientes\", \"texto\": \"Abierto\"}");
        enviar(post(base1 + "/puntos"), alta + "\"seccion\": \"Pendientes\", \"texto\": \"Detalle\", \"nivel\": 1}");
        String cerrado = enviar(post(base1 + "/puntos"), alta + "\"seccion\": \"Logros\", \"texto\": \"Listo\"}");
        enviar(post(base1 + "/puntos"), "{\"seccion\": \"Bloqueos\", \"texto\": \"Sin dueño\"}");
        long listo = ((Number) JsonPath.read(cerrado, "$.bloques[0].secciones[0].puntos[0].id")).longValue();
        enviar(patch(base1 + "/puntos/" + listo), "{\"hecho\": true}");

        String semana2 = enviar(post("/api/v1/reuniones"), "{\"tipo\": \"WEEKLY\", \"fecha\": \"2038-06-14\"}");
        String base2 = "/api/v1/reuniones/" + id(semana2);
        String tituloSemana2 = JsonPath.read(semana2, "$.titulo");

        mvc.perform(post(base2 + "/traer-pendientes").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.traidos").value(3))
                .andExpect(jsonPath("$.origen").value(JsonPath.<String>read(semana1, "$.titulo")))
                .andExpect(jsonPath("$.reunion.total").value(3))
                .andExpect(jsonPath("$.reunion.bloques[0].proyecto").value("Epsilon"))
                .andExpect(jsonPath("$.reunion.bloques[0].secciones[2].puntos[*].texto").value(contains("Abierto", "Detalle")))
                .andExpect(jsonPath("$.reunion.bloques[0].secciones[2].puntos[1].nivel").value(1))
                .andExpect(jsonPath("$.reunion.bloques[0].secciones[0].puntos", hasSize(0)))
                .andExpect(jsonPath("$.reunion.bloques[1].proyecto").value("Sin proyecto"))
                .andExpect(jsonPath("$.reunion.bloques[1].secciones[3].puntos[0].texto").value("Sin dueño"));

        mvc.perform(get(base1).with(jwt()))
                .andExpect(jsonPath("$.hechos").value(4))
                .andExpect(jsonPath("$.bloques[0].secciones[2].puntos[0].hecho").value(true))
                .andExpect(jsonPath("$.bloques[0].secciones[2].puntos[0].traspasadoId").value((int) id(semana2)))
                .andExpect(jsonPath("$.bloques[0].secciones[2].puntos[0].traspasadoTitulo").value(tituloSemana2))
                .andExpect(jsonPath("$.bloques[0].secciones[0].puntos[0].traspasadoId").doesNotExist());

        mvc.perform(post(base2 + "/traer-pendientes").with(jwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.traidos").value(0))
                .andExpect(jsonPath("$.reunion.total").value(3));

        String semana3 = enviar(post("/api/v1/reuniones"), "{\"tipo\": \"WEEKLY\", \"fecha\": \"2038-06-21\"}");
        mvc.perform(post("/api/v1/reuniones/" + id(semana3) + "/traer-pendientes").with(jwt()))
                .andExpect(jsonPath("$.traidos").value(3))
                .andExpect(jsonPath("$.origen").value(tituloSemana2));
    }

    @Test
    void traerPendientesValidaTipoYExistenciaDeAnterior() throws Exception {
        long puntual = id(enviar(post("/api/v1/reuniones"), "{\"tipo\": \"PUNTUAL\", \"fecha\": \"2038-02-02\"}"));
        long primera = id(enviar(post("/api/v1/reuniones"), "{\"tipo\": \"WEEKLY\", \"fecha\": \"1999-01-04\"}"));
        mvc.perform(post("/api/v1/reuniones/" + puntual + "/traer-pendientes").with(jwt()))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(post("/api/v1/reuniones/" + primera + "/traer-pendientes").with(jwt()))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/reuniones/999999999/traer-pendientes").with(jwt())).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/reuniones/" + primera + "/traer-pendientes")).andExpect(status().isUnauthorized());
    }

    private long crearProyecto(String nombre) throws Exception {
        String espacio = enviar(post("/api/v1/espacios"),
                "{\"nombre\": \"Espacio " + System.nanoTime() % 100000 + "\", \"color\": \"#1B4965\"}");
        String proyecto = enviar(post("/api/v1/espacios/" + id(espacio) + "/proyectos"), "{\"nombre\": \"" + nombre + "\"}");
        return id(proyecto);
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
