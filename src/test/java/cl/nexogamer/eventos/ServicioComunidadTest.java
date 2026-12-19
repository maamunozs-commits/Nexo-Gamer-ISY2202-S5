package cl.nexogamer.eventos;

import cl.nexogamer.NexoPruebas;
import cl.nexogamer.eventos.DatosComunidad.NuevoComentario;
import cl.nexogamer.eventos.DatosComunidad.NuevaValoracion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.server.ResponseStatusException;
import static cl.nexogamer.eventos.DatosPrueba.*;
import static org.assertj.core.api.Assertions.*;

@NexoPruebas
class ServicioComunidadTest {
    @Autowired ServicioComunidad servicio;

    @Test
    void validaRequisitosSegunModalidadYPersisteEventosDeAmbosTipos() {
        for (var datos : new DatosComunidad.Publicacion[]{evento("Presencial", null, null),
                evento("Presencial", "  ", null), evento("En línea", null, "")}) {
            assertThatThrownBy(() -> servicio.publicar(AUTOR, datos)).isInstanceOf(ResponseStatusException.class)
                    .hasMessageContaining("400");
        }
        long presencialId = servicio.publicar(AUTOR, presencial());
        long online = servicio.publicar(AUTOR, evento("En línea", null, "https://youtu.be/Nexo_123"));
        assertThat(presencialId).isPositive().isNotEqualTo(online);
        assertThat(servicio.esAutor(online, AUTOR)).isTrue();
        assertThat(servicio.esAutor(online, JUGADOR)).isFalse();
        assertThatThrownBy(() -> servicio.participacion(Long.MAX_VALUE, JUGADOR)).hasMessageContaining("404");
    }

    @Test
    void restringeLaGaleriaAlAutorYLimitaLaCantidadDeArchivos() throws Exception {
        long id = servicio.publicar(AUTOR, presencial());
        assertThatThrownBy(() -> servicio.agregarMedio(id, AUTOR, null, foto())).hasMessageContaining("400");
        assertThatThrownBy(() -> servicio.agregarMedio(id, AUTOR, "A".repeat(101), foto())).hasMessageContaining("400");
        assertThatThrownBy(() -> servicio.agregarMedio(id, INVITADO, "Foto", foto())).hasMessageContaining("403");
        for (int i = 0; i < 8; i++) servicio.agregarMedio(id, AUTOR, "Foto " + i, foto());
        var medios = servicio.participacion(id, INVITADO).medios();
        assertThat(medios).hasSize(8);
        assertThat(servicio.obtenerMedio(id, medios.getFirst().id()).tipo()).isEqualTo("image/jpeg");
        assertThatThrownBy(() -> servicio.agregarMedio(id, AUTOR, "Otra", foto())).hasMessageContaining("409");
        assertThatThrownBy(() -> servicio.obtenerMedio(id, Long.MAX_VALUE)).hasMessageContaining("404");
    }

    @Test
    void aplicaReglasEquivalentesADosJugadoresYNoExponeSuCorreo() {
        long id = servicio.publicar(AUTOR, presencial());
        for (String cuenta : new String[]{JUGADOR, INVITADO}) {
            servicio.comentar(id, cuenta, new NuevoComentario(" Una opinión sobre el torneo. "));
            servicio.valorar(id, cuenta, new NuevaValoracion(5));
            assertThatThrownBy(() -> servicio.compartir(id, cuenta)).hasMessageContaining("403");
        }
        var panel = servicio.participacion(id, JUGADOR);
        assertThat(panel.comentarios()).hasSize(2).allSatisfy(comentario -> {
            assertThat(comentario.autor()).doesNotContain("@");
            assertThat(comentario.contenido()).isEqualTo("Una opinión sobre el torneo.");
        });
        assertThat(panel.valoracion().cantidad()).isEqualTo(2);
        assertThat(panel.valoracion().promedio()).isEqualTo(5);
        assertThat(servicio.informacionDifusion(id).compartido()).isFalse();
        assertThat(servicio.compartir(id, AUTOR).compartido()).isTrue();
        assertThat(servicio.compartidos()).anyMatch(item -> item.id() == id);
    }
}
