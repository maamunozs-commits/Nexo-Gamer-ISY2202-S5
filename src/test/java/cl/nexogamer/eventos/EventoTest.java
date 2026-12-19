package cl.nexogamer.eventos;

import cl.nexogamer.NexoPruebas;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static cl.nexogamer.eventos.DatosPrueba.*;
import static org.assertj.core.api.Assertions.assertThat;

@NexoPruebas
class EventoTest {
    @Autowired RepositorioEventos eventos;

    @Test
    void registraModalidadAutorYCanalSegunElTipoDeEvento() {
        var presencial = eventos.save(new Evento(AUTOR, presencial(), null));
        assertThat(presencial.identificador()).isPositive();
        assertThat(presencial.esAutor(AUTOR)).isTrue();
        assertThat(presencial.esAutor(JUGADOR)).isFalse();
        assertThat(presencial.detalle().ubicacion()).isEqualTo("Sala gamer");
        assertThat(presencial.detalle().enlaceAcceso()).isNull();
        var enlace = "https://www.twitch.tv/nexogamer";
        var enLinea = eventos.save(new Evento(AUTOR, evento("En línea", null, enlace), EnlacesEventos.canalSeguro(enlace)));
        assertThat(enLinea.detalle().ubicacion()).isNull();
        assertThat(enLinea.detalle().enlaceAcceso()).isEqualTo(enlace);
        assertThat(enLinea.resumen().modalidad()).isEqualTo("En línea");
    }
}
