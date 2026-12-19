package cl.nexogamer.eventos;

import cl.nexogamer.NexoPruebas;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import static cl.nexogamer.eventos.DatosPrueba.*;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@NexoPruebas
class ControladorPaginasTest {
    @Autowired MockMvc web;
    @Autowired ServicioComunidad comunidad;

    @Test
    void portadaEsPublicaEnLasDosRutasYPresentaEventos() throws Exception {
        web.perform(get("/")).andExpect(redirectedUrl("/eventos"));
        for (var ruta : new String[]{"/eventos", "/recetas"}) {
            web.perform(get(ruta)).andExpect(status().isOk()).andExpect(view().name("inicio"))
                    .andExpect(model().attributeExists("inicio")).andExpect(content().string(containsString("Nexo Gamer")));
        }
    }

    @Test
    void filtrosValidosRenderizanResultadosYLosInvalidosUnErrorDelCampo() throws Exception {
        web.perform(get("/eventos/buscar").param("ciudad", "Santiago").param("pagina", "0"))
                .andExpect(status().isOk()).andExpect(view().name("busqueda")).andExpect(model().attributeExists("resultados"));
        web.perform(get("/eventos/buscar").param("modalidad", "inválida"))
                .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("filtros", "modalidad"))
                .andExpect(model().attributeDoesNotExist("resultados"));
    }

    @Test
    void accesoSoloSeMuestraSinSesionYDetalleSoloConSesion() throws Exception {
        web.perform(get("/eventos/acceso")).andExpect(view().name("acceso"));
        web.perform(get("/eventos/acceso").with(user(JUGADOR).roles("JUGADOR"))).andExpect(redirectedUrl("/eventos/buscar"));
        web.perform(get("/eventos/1")).andExpect(status().isFound());
        web.perform(get("/eventos/1").with(user(JUGADOR).roles("JUGADOR"))).andExpect(view().name("detalle"))
                .andExpect(model().attribute("autorEvento", false)).andExpect(model().attributeDoesNotExist("difusion"))
                .andExpect(content().string(not(containsString(AUTOR))));
        web.perform(get("/eventos/1").with(user(AUTOR).roles("ORGANIZADOR"))).andExpect(view().name("detalle"))
                .andExpect(model().attribute("autorEvento", true)).andExpect(model().attributeExists("difusion"));
    }

    @Test
    void sirveFotoYRedirigeAlCanalConfigurado() throws Exception {
        web.perform(get("/eventos/1/foto").with(user(JUGADOR).roles("JUGADOR")))
                .andExpect(status().isOk()).andExpect(content().contentType("image/jpeg"));
        long id = comunidad.publicar(AUTOR, evento("En línea", null, "https://www.twitch.tv/nexogamer"));
        web.perform(get("/eventos/{id}/canal", id).with(user(JUGADOR).roles("JUGADOR")))
                .andExpect(status().isSeeOther()).andExpect(redirectedUrl("https://www.twitch.tv/nexogamer"));
        web.perform(get("/eventos/{id}", Long.MAX_VALUE).with(user(JUGADOR).roles("JUGADOR")))
                .andExpect(status().isNotFound());
    }
}
