package cl.nexogamer.eventos;

import cl.nexogamer.NexoPruebas;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import static cl.nexogamer.eventos.DatosPrueba.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@NexoPruebas
class ControladorComunidadApiTest {
    @Autowired MockMvc api;
    @Autowired ObjectMapper json;
    @Autowired ServicioComunidad servicio;

    @Test
    void apiPublicaPersisteMultimediaYActualizaSoloLaValoracionPropia() throws Exception {
        var autor = jwt().jwt(jwt -> jwt.subject(AUTOR)).authorities(new SimpleGrantedAuthority("ROLE_ORGANIZADOR"));
        var jugador = jwt().jwt(jwt -> jwt.subject(JUGADOR)).authorities(new SimpleGrantedAuthority("ROLE_JUGADOR"));
        var publicacion = json.writeValueAsString(presencial());
        api.perform(post("/api/eventos").with(jugador).contentType(MediaType.APPLICATION_JSON).content(publicacion))
                .andExpect(status().isForbidden());
        var creado = api.perform(post("/api/eventos").with(autor).contentType(MediaType.APPLICATION_JSON).content(publicacion))
                .andExpect(status().isCreated()).andReturn();
        long id = json.readTree(creado.getResponse().getContentAsString()).get("id").asLong();
        api.perform(post("/api/eventos/{id}/compartir", id).with(autor)).andExpect(jsonPath("$.compartido").value(true));
        api.perform(multipart("/api/eventos/{id}/medios", id).file(foto()).param("titulo", "Foto").with(autor))
                .andExpect(status().isCreated());
        long medio = servicio.participacion(id, JUGADOR).medios().getFirst().id();
        api.perform(get("/api/eventos/{id}/medios/{medio}", id, medio).with(jugador))
                .andExpect(header().string("Cache-Control", "no-store")).andExpect(content().contentType("image/jpeg"));
        api.perform(post("/api/eventos/{id}/comentarios", id).with(jugador).contentType(MediaType.APPLICATION_JSON)
                .content("{\"contenido\":\"Comparte tu experiencia\"}")).andExpect(status().isCreated());
        for (int puntuacion : new int[] {1, 5}) {
            api.perform(put("/api/eventos/{id}/valoracion", id).with(jugador).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"puntuacion\":" + puntuacion + "}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.cantidad").value(1))
                    .andExpect(jsonPath("$.propia").value(puntuacion));
        }
        api.perform(get("/api/eventos/{id}/participacion", id).with(jugador))
                .andExpect(jsonPath("$.comentarios[0].contenido").value("Comparte tu experiencia"))
                .andExpect(jsonPath("$.valoracion.promedio").value(5.0));
    }
}
