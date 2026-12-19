package cl.nexogamer.eventos;

import cl.nexogamer.NexoPruebas;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.assertj.core.api.Assertions.assertThat;

@NexoPruebas
class AvisoTest {
    @Autowired RepositorioAvisos avisos;

    @Test
    void proyectaMarcaYMensajeParaLaPortada() {
        var banner = avisos.findAllByOrderByIdAsc().getFirst().banner();
        assertThat(banner.marca()).isNotBlank();
        assertThat(banner.mensaje()).isNotBlank();
    }
}
