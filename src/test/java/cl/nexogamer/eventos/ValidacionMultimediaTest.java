package cl.nexogamer.eventos;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ValidacionMultimediaTest {
    private final ValidacionMultimedia multimedia = new ValidacionMultimedia();

    @Test
    void normalizaImagenesSegunElFormatoReal() throws Exception {
        assertThat(multimedia.validar(DatosPrueba.foto()).tipo()).isEqualTo("image/jpeg");
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3, 3, BufferedImage.TYPE_INT_RGB), "png", bytes);
        var archivo = archivo("image/png", bytes.toByteArray());
        assertThat(multimedia.validar(archivo).datos()).isNotEmpty();
        error(415, archivo("image/jpeg", bytes.toByteArray()));
        error(415, archivo("image/png", new byte[]{1, 2, 3}));
        error(415, archivo("text/plain", new byte[]{1, 2, 3}));
    }

    @Test
    void aplicaLimitesYTraduceUnErrorDeLectura() throws Exception {
        error(400, null);
        error(400, archivo("image/png", new byte[0]));
        var ilegible = mock(MultipartFile.class);
        when(ilegible.getContentType()).thenReturn("image/png");
        when(ilegible.getSize()).thenReturn(200L);
        when(ilegible.getBytes()).thenThrow(new IOException("lectura no disponible"));
        error(400, ilegible);
        error(413, archivo("image/jpeg", new byte[4 * 1024 * 1024 + 1]));
        error(413, archivo("video/mp4", new byte[10 * 1024 * 1024 + 1]));
    }

    @Test
    void compruebaTamanoYMarcaDeCabeceraDelFormatoMp4() {
        var valido = ByteBuffer.allocate(24).putInt(24).put("ftypisom".getBytes(StandardCharsets.US_ASCII)).array();
        assertThat(multimedia.validar(archivo("video/mp4", valido)).datos()).containsExactly(valido);
        error(415, archivo("video/mp4", new byte[4]));
        error(415, archivo("video/mp4", ByteBuffer.allocate(24).putInt(99).array()));
        error(415, archivo("video/mp4", ByteBuffer.allocate(24).putInt(24)
                .put("ftypotro".getBytes(StandardCharsets.US_ASCII)).array()));
    }

    private void error(int estado, MultipartFile archivo) {
        assertThatThrownBy(() -> multimedia.validar(archivo)).isInstanceOfSatisfying(
                ResponseStatusException.class, error -> assertThat(error.getStatusCode().value()).isEqualTo(estado));
    }

    private MockMultipartFile archivo(String tipo, byte[] datos) {
        return new MockMultipartFile("archivo", "archivo", tipo, datos);
    }
}
