package cl.nexogamer.eventos;

import java.security.Principal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import static org.assertj.core.api.Assertions.assertThat;

class ModeloNavegacionTest {
    @Test
    void diferenciaVisitanteJugadorYOrganizador() {
        var navegacion = new ModeloNavegacion();
        assertThat(navegacion.autenticado(null)).isFalse();
        assertThat(navegacion.organizador(null)).isFalse();
        assertThat(navegacion.autenticado((Principal) () -> "jugador")).isTrue();
        for (var rol : List.of("ROLE_JUGADOR", "ROLE_ORGANIZADOR")) {
            var cuenta = new UsernamePasswordAuthenticationToken("cuenta", "", List.of(new SimpleGrantedAuthority(rol)));
            assertThat(navegacion.organizador(cuenta)).isEqualTo(rol.equals("ROLE_ORGANIZADOR"));
        }
    }
}
