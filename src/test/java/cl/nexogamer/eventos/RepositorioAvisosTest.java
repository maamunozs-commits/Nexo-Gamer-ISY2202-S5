package cl.nexogamer.eventos;

import cl.nexogamer.NexoPruebas;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import static org.assertj.core.api.Assertions.assertThat;

@NexoPruebas
class RepositorioAvisosTest {
    @Autowired RepositorioAvisos avisos;

    @Test
    void recuperaLosAvisosEnElOrdenDeSusIdentificadores() {
        var lista = avisos.findAllByOrderByIdAsc();
        assertThat(lista).hasSizeGreaterThanOrEqualTo(2);
        assertThat(lista.getFirst()).isEqualTo(avisos.findById(1L).orElseThrow());
    }
}
