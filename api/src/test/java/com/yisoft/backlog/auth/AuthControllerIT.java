package com.yisoft.backlog.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.yisoft.backlog.soporte.PruebaIntegracion;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Pruebas de integración del flujo de sesión contra PostgreSQL real: login, acceso protegido,
 * rotación del token de refresco, detección de reutilización y logout.
 */
class AuthControllerIT extends PruebaIntegracion {

    private static final String COOKIE = "backlog_refresh";

    @Autowired
    private MockMvc mvc;

    @Test
    void loginValidoEntregaAccessTokenYCookieHttpOnly() throws Exception {
        MvcResult resultado = login(PASSWORD, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        String setCookie = resultado.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).contains(COOKIE + "=", "HttpOnly", "SameSite=Strict", "Path=/api/v1/auth", "Max-Age=");
    }

    @Test
    void loginSinRecordarEmiteCookieDeSesion() throws Exception {
        MvcResult resultado = login(PASSWORD, false).andExpect(status().isOk()).andReturn();

        assertThat(resultado.getResponse().getHeader(HttpHeaders.SET_COOKIE)).doesNotContain("Max-Age=");
    }

    @Test
    void loginInvalidoRespondeProblemDetail401() throws Exception {
        login("otra-contrasena", false)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Credenciales inválidas"));
    }

    @Test
    void loginSinCamposRespondeErroresDeValidacion() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.usuario").exists())
                .andExpect(jsonPath("$.errores.password").exists());
    }

    @Test
    void endpointProtegidoSinTokenResponde401() throws Exception {
        mvc.perform(get("/api/v1/usuarios/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void meDevuelveElUsuarioDelToken() throws Exception {
        String accessToken = accessToken(login(PASSWORD, false).andReturn());

        mvc.perform(get("/api/v1/usuarios/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("adrian"));
    }

    @Test
    void refreshRotaElTokenYReusarElAnteriorRevocaLaSesion() throws Exception {
        Cookie original = cookie(login(PASSWORD, true).andReturn());

        Cookie rotada = cookie(mvc.perform(post("/api/v1/auth/refresh").cookie(original))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn());
        assertThat(rotada.getValue()).isNotEqualTo(original.getValue());

        mvc.perform(post("/api/v1/auth/refresh").cookie(original)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").cookie(rotada)).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevocaElTokenYExpiraLaCookie() throws Exception {
        Cookie sesion = cookie(login(PASSWORD, true).andReturn());

        MvcResult resultado = mvc.perform(post("/api/v1/auth/logout").cookie(sesion))
                .andExpect(status().isNoContent())
                .andReturn();
        assertThat(resultado.getResponse().getHeader(HttpHeaders.SET_COOKIE)).contains("Max-Age=0");

        mvc.perform(post("/api/v1/auth/refresh").cookie(sesion)).andExpect(status().isUnauthorized());
    }

    private ResultActions login(String password, boolean recordar)
            throws Exception {
        String cuerpo = """
                {"usuario": "adrian", "password": "%s", "recordar": %s}
                """.formatted(password, recordar);
        return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private static String accessToken(MvcResult resultado) throws Exception {
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.accessToken");
    }

    private static Cookie cookie(MvcResult resultado) {
        Cookie cookie = resultado.getResponse().getCookie(COOKIE);
        assertThat(cookie).isNotNull();
        return cookie;
    }
}
