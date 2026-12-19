package cl.nexogamer.eventos;

import cl.nexogamer.eventos.DatosComunidad.Archivo;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import static org.assertj.core.api.Assertions.assertThat;

class RespuestaMultimediaTest {
    @Test
    void elContenidoPrivadoDeclaraSuTipoYNoSeGuardaEnCache() throws Exception {
        var respuesta = RespuestaMultimedia.de(new Archivo("image/png", new byte[]{7, 1, 4}));
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respuesta.getHeaders().getCacheControl()).isEqualTo("no-store");
        assertThat(respuesta.getHeaders().getContentType().toString()).isEqualTo("image/png");
        assertThat(respuesta.getBody().getContentAsByteArray()).containsExactly(7, 1, 4);
    }
}
