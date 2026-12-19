package cl.nexogamer.eventos;

import cl.nexogamer.NexoPruebas;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.ReflectionTestUtils;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@NexoPruebas
class CatalogoEventosTest {
    @Autowired CatalogoEventos catalogo;

    @Test
    void consultaDatosYLosFiltrosTratanComodinesComoCaracteresLiterales() {
        assertThat(catalogo.inicio().recientes()).isNotEmpty();
        assertThat(catalogo.inicio().avisos()).isNotEmpty();
        assertThat(catalogo.buscar(new FiltrosEventos(null,null,null,null,null,null,null,null)).total()).isPositive();
        assertThat(catalogo.buscar(new FiltrosEventos(" %_! ",null,null,null,null,null,null,0)).total()).isZero();
        assertThat(catalogo.detalle(1).evento().nombre()).isNotBlank();
        assertThat(catalogo.foto(1).exists()).isTrue();
    }

    @Test
    void devuelve404CuandoLaFotoRegistradaNoSePuedeServir() {
        var eventos = mock(RepositorioEventos.class);
        var datos = new Evento();
        when(eventos.findById(1L)).thenReturn(Optional.of(datos));
        var catalogoAislado = new CatalogoEventos(eventos, mock(RepositorioAvisos.class));
        for (var nombre : new String[]{"foto-no-existente.jpg", "formato-no-permitido.png"}) {
            ReflectionTestUtils.setField(datos, "fotoDetalle", nombre);
            assertThatThrownBy(() -> catalogoAislado.foto(1)).hasMessageContaining("404");
        }
    }
}
