package cl.nexogamer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import static org.assertj.core.api.Assertions.assertThat;

@NexoPruebas
class AplicacionEventosTest {
    @Autowired ApplicationContext aplicacion;

    @Test
    void iniciaLaAplicacionRealConElCatalogoYLasCuentas() {
        assertThat(aplicacion.getBean(AplicacionEventos.class)).isNotNull();
        assertThat(aplicacion.containsBean("repositorioEventos")).isTrue();
        assertThat(aplicacion.containsBean("repositorioCuentas")).isTrue();
    }
}
