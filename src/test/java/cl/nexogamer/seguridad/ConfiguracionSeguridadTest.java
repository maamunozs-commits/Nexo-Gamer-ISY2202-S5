package cl.nexogamer.seguridad;

import cl.nexogamer.NexoPruebas;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@NexoPruebas
class ConfiguracionSeguridadTest {
    private static final String JUGADOR = "jugador@nexogamer.test";
    private static final String CLAVE_DEMO = "NexoDemo!27A";

    @Autowired MockMvc web;
    @Autowired ObjectMapper json;

    @Test
    void protegeURLsConJWTYExigeCSRFParaFormulariosWeb() throws Exception {
        web.perform(get("/eventos")).andExpect(status().isOk()).andExpect(header()
                .string("Content-Security-Policy", containsString("default-src 'none'")));
        web.perform(get("/api/eventos/1").header("Authorization","Bearer no-es-un-token"))
                .andExpect(status().isUnauthorized());
        web.perform(get("/eventos/publicar").with(user("jugador@nexogamer.test").roles("JUGADOR")))
                .andExpect(status().isForbidden());
        web.perform(post("/eventos/1/comentarios").with(user("jugador@nexogamer.test").roles("JUGADOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void rechazaUnaClaveJWTDeLongitudInsuficiente() {
        var corta = Base64.getEncoder().encodeToString(new byte[31]);
        assertThatThrownBy(() -> new ConfiguracionSeguridad().llaveJwt(corta))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("32 bytes");
    }

    @ParameterizedTest(name = "{0} {1} responde {2} sin sesión")
    @CsvSource({
        "GET, /eventos, 200",
        "GET, /recetas, 200",
        "GET, /eventos/buscar, 200",
        "GET, /eventos/acceso, 200",
        "GET, /css/estilos.css, 200",
        "GET, /img/marca.svg, 200",
        "GET, /api/eventos, 200",
        "GET, /api/eventos/inicio, 200",
        "GET, /eventos/1, 302",
        "GET, /eventos/1/foto, 302",
        "GET, /eventos/1/medios/1, 302",
        "GET, /eventos/1/canal, 302",
        "GET, /eventos/comunidad, 302",
        "GET, /eventos/publicar, 302",
        "POST, /eventos/publicar, 302",
        "POST, /eventos/1/medios, 302",
        "POST, /eventos/1/comentarios, 302",
        "POST, /eventos/1/valoracion, 302",
        "POST, /eventos/1/compartir, 302",
        "GET, /api/eventos/1, 401",
        "GET, /api/eventos/1/foto, 401",
        "GET, /api/eventos/1/participacion, 401",
        "GET, /api/eventos/1/medios/1, 401",
        "POST, /api/eventos, 401",
        "POST, /api/eventos/1/medios, 401",
        "POST, /api/eventos/1/compartir, 401",
        "POST, /api/eventos/1/comentarios, 401",
        "PUT, /api/eventos/1/valoracion, 401"
    })
    void validaLaMatrizDeRutasSinSesion(String metodo, String ruta, int esperado) throws Exception {
        var solicitud = request(HttpMethod.valueOf(metodo), ruta);
        if (ruta.startsWith("/eventos") && "POST".equals(metodo)) {
            // Se valida el control de acceso con el formulario ya provisto de CSRF.
            solicitud.with(csrf());
        }
        var respuesta = web.perform(solicitud).andExpect(status().is(esperado));
        if (esperado == 302) {
            respuesta.andExpect(redirectedUrlPattern("**/eventos/acceso"));
        }
    }

    @ParameterizedTest(name = "El jugador carece de permiso en {0} {1}")
    @CsvSource({
        "GET, /eventos/publicar",
        "POST, /eventos/publicar",
        "POST, /eventos/1/medios",
        "POST, /eventos/1/compartir",
        "POST, /api/eventos",
        "POST, /api/eventos/1/medios",
        "POST, /api/eventos/1/compartir"
    })
    void limitaAlOrganizadorLasRutasDeGestion(String metodo, String ruta) throws Exception {
        var solicitud = request(HttpMethod.valueOf(metodo), ruta);
        if (ruta.startsWith("/api/")) {
            solicitud.with(jwt().jwt(token -> token.subject(JUGADOR))
                    .authorities(new SimpleGrantedAuthority("ROLE_JUGADOR")));
        } else {
            solicitud.with(user(JUGADOR).roles("JUGADOR")).with(csrf());
        }
        web.perform(solicitud).andExpect(status().isForbidden());
    }

    @Test
    void compruebaLaSeparacionEntreLaSesionWebYElTokenDeLaApi() throws Exception {
        var acceso = web.perform(post("/eventos/acceso").with(csrf())
                .param("correo", JUGADOR).param("clave", CLAVE_DEMO))
                .andExpect(redirectedUrl("/eventos/buscar")).andReturn();
        var sesion = (MockHttpSession) acceso.getRequest().getSession(false);
        web.perform(get("/eventos/1").session(sesion)).andExpect(status().isOk());
        web.perform(get("/api/eventos/1").session(sesion)).andExpect(status().isUnauthorized());

        var login = web.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("correo", JUGADOR, "clave", CLAVE_DEMO))))
                .andExpect(status().isOk()).andReturn();
        var autorizacion = "Bearer " + json.readTree(login.getResponse().getContentAsString()).get("token").asText();
        web.perform(get("/api/eventos/1").header("Authorization", autorizacion)).andExpect(status().isOk());
        web.perform(get("/eventos/1").header("Authorization", autorizacion))
                .andExpect(redirectedUrlPattern("**/eventos/acceso"));
    }
}
