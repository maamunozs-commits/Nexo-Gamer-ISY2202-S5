package cl.nexogamer.eventos;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class DatosComunidadTest {
    @Test
    void validaCamposObligatoriosYRangoDeValoraciones() {
        try (var fabrica = Validation.buildDefaultValidatorFactory()) {
            var validador = fabrica.getValidator();
            assertThat(validador.validate(DatosPrueba.presencial())).isEmpty();
            assertThat(validador.validate(new DatosComunidad.NuevoComentario(" "))).isNotEmpty();
            assertThat(validador.validate(new DatosComunidad.NuevoComentario("a".repeat(601)))).isNotEmpty();
            assertThat(validador.validate(new DatosComunidad.NuevaValoracion(0))).isNotEmpty();
            assertThat(validador.validate(new DatosComunidad.NuevaValoracion(6))).isNotEmpty();
            assertThat(validador.validate(new DatosComunidad.NuevaValoracion(5))).isEmpty();
        }
    }

    @Test
    void distingueElTipoDeMedioParaRenderizarLaGaleria() {
        assertThat(new DatosComunidad.Medio(1, "video/mp4", "Resumen").video()).isTrue();
        assertThat(new DatosComunidad.Medio(2, "image/jpeg", "Foto").video()).isFalse();
    }

    @org.junit.jupiter.api.Test
    void comparaContenidoDeArchivosSinExponerBytes() {
        var a=new DatosComunidad.Archivo("image/jpeg",new byte[]{1,2});
        var b=new DatosComunidad.Archivo("image/jpeg",new byte[]{1,2});
        org.assertj.core.api.Assertions.assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
        org.assertj.core.api.Assertions.assertThat(a).isNotEqualTo(new DatosComunidad.Archivo("image/png",new byte[]{1,2}));
        org.assertj.core.api.Assertions.assertThat(a).isNotEqualTo(new DatosComunidad.Archivo("image/jpeg",new byte[]{3}));
        org.assertj.core.api.Assertions.assertThat(a).isNotEqualTo("archivo");
        org.assertj.core.api.Assertions.assertThat(a.toString()).contains("bytes=2");
    }
}
