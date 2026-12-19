package cl.nexogamer.eventos;

import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.core.io.ClassPathResource;
import java.io.IOException;
import cl.nexogamer.eventos.DatosComunidad.Publicacion;

final class DatosPrueba {
    static final String AUTOR = "organizador@nexogamer.test";
    static final String JUGADOR = "jugador@nexogamer.test";
    static final String INVITADO = "invitado@nexogamer.test";

    static Publicacion evento(String modalidad, String ubicacion, String enlace) {
        return new Publicacion("Torneo de prueba", "Rocket League", "Torneo", "Chile", "Santiago",
                LocalDate.of(2027, 2, 5), LocalTime.of(15, 0), modalidad, "Resumen del torneo",
                "Descripción verificable del torneo.", ubicacion, enlace, "Nexo Gamer", "Registro", "Recepción");
    }

    static Publicacion presencial() {
        return evento("Presencial", "Sala gamer", null);
    }

    static MockMultipartFile foto() throws IOException {
        try (var fuente = new ClassPathResource("galeria/control-detalle.jpg").getInputStream()) {
            return new MockMultipartFile("archivo", "captura.jpg", "image/jpeg", fuente);
        }
    }
}
