package cl.nexogamer.eventos;

import cl.nexogamer.NexoPruebas;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@NexoPruebas
class ControladorEventosApiTest {
    @Autowired MockMvc api;

    @Test
    void catalogoPublicoYDetallePrivadoUsanRegistrosDeMySql() throws Exception {
        api.perform(get("/api/eventos/inicio")).andExpect(status().isOk()).andExpect(jsonPath("$.recientes").isArray());
        api.perform(get("/api/eventos").param("ciudad", "Santiago")).andExpect(status().isOk())
                .andExpect(jsonPath("$.eventos").isArray()).andExpect(jsonPath("$.pagina").value(0));
        api.perform(get("/api/eventos").param("pagina", "-1")).andExpect(status().isBadRequest());
        api.perform(get("/api/eventos/1")).andExpect(status().isUnauthorized());
        var jugador = jwt().jwt(jwt -> jwt.subject(DatosPrueba.JUGADOR)).authorities(new SimpleGrantedAuthority("ROLE_JUGADOR"));
        api.perform(get("/api/eventos/1").with(jugador)).andExpect(jsonPath("$.evento.id").value(1));
        api.perform(get("/api/eventos/1/foto").with(jugador)).andExpect(content().contentType("image/jpeg"));
        api.perform(get("/api/eventos/{id}", Long.MAX_VALUE).with(jugador)).andExpect(status().isNotFound());
    }
}
