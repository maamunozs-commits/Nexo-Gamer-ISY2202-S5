package cl.nexogamer.eventos;

import cl.nexogamer.NexoPruebas;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.LinkedMultiValueMap;
import static cl.nexogamer.eventos.DatosPrueba.*;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@NexoPruebas
class ControladorComunidadWebTest {
    @Autowired MockMvc web;
    @Autowired ServicioComunidad servicio;

    @Test
    void publicarMuestraFormularioValidaDatosYPersisteComoOrganizador() throws Exception {
        var autor = user(AUTOR).roles("ORGANIZADOR");
        web.perform(get("/eventos/publicar").with(autor)).andExpect(view().name("publicar"))
                .andExpect(model().attributeExists("datos"));
        web.perform(post("/eventos/publicar").with(autor).with(csrf()))
                .andExpect(view().name("publicar")).andExpect(model().attributeHasErrors("datos"));
        var formulario = new LinkedMultiValueMap<String, String>();
        var campos = presencial();
        formulario.set("nombre", campos.nombre());
        formulario.set("videojuego", campos.videojuego());
        formulario.set("categoria", campos.categoria());
        formulario.set("pais", campos.pais());
        formulario.set("ciudad", campos.ciudad());
        formulario.set("fecha", campos.fecha().toString());
        formulario.set("hora", campos.hora().toString());
        formulario.set("modalidad", campos.modalidad());
        formulario.set("resumen", campos.resumen());
        formulario.set("descripcion", campos.descripcion());
        formulario.set("organizador", campos.organizador());
        formulario.set("requisitos", campos.requisitos());
        formulario.set("inscripcion", campos.inscripcion());
        web.perform(post("/eventos/publicar").with(autor).with(csrf()).params(formulario))
                .andExpect(view().name("publicar")).andExpect(model().attribute("aviso", containsString("ubicación")));
        formulario.set("ubicacion", campos.ubicacion());
        web.perform(post("/eventos/publicar").with(autor).with(csrf()).params(formulario))
                .andExpect(status().isFound()).andExpect(flash().attribute("confirmacion", "Evento publicado."));
    }

    @Test
    void galeriaAceptaArchivoValidoYAplicaPermisosYErroresDeFormulario() throws Exception {
        long id = servicio.publicar(AUTOR, presencial());
        var autor = user(AUTOR).roles("ORGANIZADOR");
        web.perform(multipart("/eventos/{id}/medios", id).file(foto()).param("titulo", "Foto")
                .with(autor).with(csrf())).andExpect(flash().attributeExists("confirmacion"));
        long medio = servicio.participacion(id, AUTOR).medios().getFirst().id();
        web.perform(get("/eventos/{id}/medios/{medio}", id, medio).with(user(JUGADOR).roles("JUGADOR")))
                .andExpect(status().isOk()).andExpect(content().contentType("image/jpeg"));
        web.perform(multipart("/eventos/{id}/medios", id).file(foto()).param("titulo", " ")
                .with(autor).with(csrf())).andExpect(flash().attributeExists("aviso"));
        web.perform(multipart("/eventos/{id}/medios", Long.MAX_VALUE).file(foto()).param("titulo", "Archivo")
                .with(autor).with(csrf())).andExpect(status().isNotFound());
        web.perform(multipart("/eventos/{id}/medios", id).file(foto()).param("titulo", "Archivo")
                .with(user(JUGADOR).roles("ORGANIZADOR")).with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    void comentariosValoracionesYDifusionSeRenderizanEnComunidad() throws Exception {
        long id = servicio.publicar(AUTOR, presencial());
        var jugador = user(JUGADOR).roles("JUGADOR");
        web.perform(post("/eventos/{id}/comentarios", id).param("contenido"," ")
                .with(jugador).with(csrf())).andExpect(flash().attributeExists("aviso"));
        web.perform(post("/eventos/{id}/comentarios", id).param("contenido","Comentario válido")
                .with(jugador).with(csrf())).andExpect(flash().attributeExists("confirmacion"));
        web.perform(post("/eventos/{id}/valoracion", id).param("puntuacion","0")
                .with(jugador).with(csrf())).andExpect(flash().attributeExists("aviso"));
        web.perform(post("/eventos/{id}/valoracion", id).param("puntuacion","5")
                .with(jugador).with(csrf())).andExpect(flash().attributeExists("confirmacion"));
        web.perform(post("/eventos/{id}/compartir", id).with(user(AUTOR).roles("ORGANIZADOR")).with(csrf()))
                .andExpect(flash().attributeExists("confirmacion"));
        web.perform(get("/eventos/comunidad").with(jugador)).andExpect(view().name("comunidad"))
                .andExpect(content().string(containsString("Torneo de prueba")));
        web.perform(get("/eventos/{id}", id).with(jugador)).andExpect(content().string(containsString("Comentario válido")));
    }

    @Test
    void elComentarioConSignosDeAnguloSeMuestraComoTexto() throws Exception {
        long id = servicio.publicar(AUTOR, presencial());
        var jugador = user(JUGADOR).roles("JUGADOR");
        web.perform(post("/eventos/{id}/comentarios", id).param("contenido", "Club <Campeón>")
                .with(jugador).with(csrf())).andExpect(flash().attributeExists("confirmacion"));
        web.perform(get("/eventos/{id}", id).with(jugador)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Club &lt;Campeón&gt;")));
    }
}
