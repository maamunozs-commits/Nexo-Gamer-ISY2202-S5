package cl.nexogamer.eventos;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class FiltrosEventosTest {
    @Test
    void usaLaPrimeraPaginaSiNoSeSolicitaOtra() {
        assertThat(new FiltrosEventos(null,null,null,null,null,null,null,null).indice()).isZero();
        assertThat(new FiltrosEventos(null,null,null,null,null,null,null,2).indice()).isEqualTo(2);
    }
}
