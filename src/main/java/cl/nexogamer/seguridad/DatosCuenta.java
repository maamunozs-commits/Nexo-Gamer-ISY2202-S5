package cl.nexogamer.seguridad;

import jakarta.validation.constraints.*;

final class DatosCuenta {
    private DatosCuenta() {}

    record Registro(@NotBlank @Size(max=100) String nombre,
                    @NotBlank @Email @Size(max=160) String correo,
                    @NotBlank @Size(min=12,max=64) String clave,
                    @NotBlank @Size(max=64) String confirmar,
                    @NotBlank @Pattern(regexp="JUGADOR|ORGANIZADOR|EMPRESA") String rol) {}

    record Perfil(@NotBlank @Size(max=100) String nombre,
                  @NotBlank @Size(max=60) String alias,
                  @Size(max=255) String juegos,
                  @NotBlank @Pattern(regexp="marca\\.svg|arena\\.jpg|consola\\.jpg|estacion\\.jpg") String avatar,
                  boolean notificaciones) {}

    record Aviso(@NotBlank @Size(max=100) String marca,
                 @NotBlank @Size(max=255) String mensaje,
                 @NotBlank @Pattern(regexp="INICIO|CATALOGO|EVENTO") String seccion,
                 Long eventoId) {}

    record Publicidad(long id,String marca,String mensaje,String seccion,Long eventoId) {}
    record EventoDisponible(long id,String nombre) {}
}
