package cl.nexogamer.eventos;

import cl.nexogamer.NexoPruebas;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.assertj.core.api.Assertions.assertThat;

@NexoPruebas
class RepositorioEventosTest {
    @Autowired RepositorioEventos eventos;

    @Test
    void lasConsultasDePortadaLimitanLosResultadosYLocalizanPorId() {
        assertThat(eventos.findTop3ByOrderByPublicadoEnDescIdDesc()).hasSize(3);
        assertThat(eventos.findTop3ByOrderByPopularidadDescIdAsc()).hasSize(3);
        assertThat(eventos.bloquear(1)).isPresent();
        assertThat(eventos.findById(Long.MAX_VALUE)).isEmpty();
    }
}
