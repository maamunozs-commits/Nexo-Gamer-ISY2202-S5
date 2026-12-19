package cl.nexogamer.seguridad;

import cl.nexogamer.NexoPruebas;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.assertj.core.api.Assertions.assertThat;

@NexoPruebas
class RepositorioCuentasTest {
    @Autowired RepositorioCuentas cuentas;

    @Test
    void encuentraLasTresCuentasSemillaYOmiteCorreosInexistentes() {
        assertThat(cuentas.findAll()).extracting(Cuenta::rol).containsExactlyInAnyOrder("JUGADOR", "JUGADOR", "ORGANIZADOR");
        assertThat(cuentas.findById("nadie@nexogamer.test")).isEmpty();
    }
}
