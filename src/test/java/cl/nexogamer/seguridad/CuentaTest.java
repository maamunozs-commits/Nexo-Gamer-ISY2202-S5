package cl.nexogamer.seguridad;

import cl.nexogamer.NexoPruebas;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.assertj.core.api.Assertions.assertThat;

@NexoPruebas
class CuentaTest {
    @Autowired RepositorioCuentas cuentas;
    @Autowired PasswordEncoder codificador;

    @Test
    void cargaCorreoRolYHashSinGuardarLaClaveEnClaro() {
        var cuenta = cuentas.findById("jugador@nexogamer.test").orElseThrow();
        assertThat(cuenta.correo()).isEqualTo("jugador@nexogamer.test");
        assertThat(cuenta.rol()).isEqualTo("JUGADOR");
        assertThat(cuenta.claveHash()).isNotEqualTo("NexoDemo!27A");
        assertThat(codificador.matches("NexoDemo!27A", cuenta.claveHash())).isTrue();
    }
}
