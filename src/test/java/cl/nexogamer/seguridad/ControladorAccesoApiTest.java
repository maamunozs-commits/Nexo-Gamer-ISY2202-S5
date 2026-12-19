package cl.nexogamer.seguridad;

import cl.nexogamer.NexoPruebas;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@NexoPruebas
class ControladorAccesoApiTest {
    @Autowired MockMvc api;
    @Autowired ObjectMapper json;

    @ParameterizedTest
    @CsvSource({"jugador@nexogamer.test,NexoDemo!27A,JUGADOR",
            "invitado@nexogamer.test,NexoDemo!27B,JUGADOR",
            "organizador@nexogamer.test,NexoDemo!27C,ORGANIZADOR"})
    void tresCuentasRecibenTokenRealYAccedenASuAPI(String correo, String clave, String rol) throws Exception {
        var acceso = api.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("correo", correo, "clave", clave))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEn").value(900)).andExpect(jsonPath("$.roles[0]").value(rol)).andReturn();
        var token = json.readTree(acceso.getResponse().getContentAsString()).get("token").asText();
        api.perform(get("/api/eventos/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.evento.id").value(1));
    }

    @Test
    void rechazaCredencialesIncorrectasYLimitaLongitudEnBytes() throws Exception {
        var uri = "/api/login";
        api.perform(post(uri).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("correo", "jugador@nexogamer.test", "clave", "otra"))))
                .andExpect(status().isUnauthorized());
        api.perform(post(uri).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("correo", "jugador@nexogamer.test", "clave", "á".repeat(40)))))
                .andExpect(status().isBadRequest());
        api.perform(post(uri).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("correo", "no-es-correo", "clave", "otra"))))
                .andExpect(status().isBadRequest());
    }
}
