package cl.nexogamer.eventos;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;

class EnlacesEventosTest {
    @Test
    void admiteOrigenLocalOHTTPSYResuelveLaFicha() {
        assertThat(new EnlacesEventos("http://localhost:8090").evento(9).toString())
                .isEqualTo("http://localhost:8090/eventos/9");
        assertThat(new EnlacesEventos("https://nexogamer.test/").evento(2).toString())
                .isEqualTo("https://nexogamer.test/eventos/2");
        for (var valor : new String[] {"mal formado", "https://nexogamer.test/ruta", "https://nexogamer.test/?x=1",
                "https://nexogamer.test/#seccion", "http://nexogamer.test", "https://usuario@nexogamer.test"}) {
            assertThatThrownBy(() -> new EnlacesEventos(valor)).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void aceptaCanalesConFormatosDirectosEnTwitchYYouTube() {
        var origen = new EnlacesEventos("https://nexogamer.test");
        for (var enlace : new String[] {"https://twitch.tv/comunidad", "https://youtu.be/abcd_X1",
                 "https://www.youtube.com/watch?v=abcd_X1", "https://youtube.com/live/abcd_X1"}) {
            assertThat(origen.exigirCanal(enlace).toString()).isEqualTo(enlace);
        }
    }

    @Test
    void aplicaLaMismaListaDeSitiosYDeRutasAQuienPublica() {
        for (var enlace : new String[] {null, " ", "otro dato", "http://twitch.tv/comunidad",
                "https://twitch.tv:444/comunidad", "https://twitch.tv/comunidad?c=d",
                "https://twitch.tv/comunidad/otra", "https://www.youtube.com/otro",
                "https://www.youtube.com/watch", "https://www.youtube.com/watch?v=xx",
                "https://videos.nexogamer.test/live/abcd_X1"}) {
            assertThat(EnlacesEventos.canalSeguro(enlace)).isNull();
        }
        assertThatThrownBy(() -> new EnlacesEventos("https://nexogamer.test").exigirCanal(""))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("404");
    }

    @org.junit.jupiter.api.Test
    void rechazaParametrosYFragmentosNoAutorizados() {
        org.assertj.core.api.Assertions.assertThat(EnlacesEventos.canalSeguro("https://youtu.be/abcdefghijk?next=externo")).isNull();
        org.assertj.core.api.Assertions.assertThat(EnlacesEventos.canalSeguro("https://www.twitch.tv/nexogamer#externo")).isNull();
        org.assertj.core.api.Assertions.assertThat(EnlacesEventos.canalSeguro("https://www.youtube.com/live/abcdefghijk?next=externo")).isNull();
        org.assertj.core.api.Assertions.assertThat(EnlacesEventos.canalSeguro("https://youtu.be/abcdefghijk")).isNotNull();
    }
}
