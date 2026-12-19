package cl.nexogamer.seguridad;

import cl.nexogamer.seguridad.DatosCuenta.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
class ServicioCuentas {
    private final JdbcClient base;
    private final PasswordEncoder codificador;
    ServicioCuentas(JdbcClient base, PasswordEncoder codificador) {
        this.base=base;
        this.codificador=codificador;
    }

    void registrar(Registro datos) {
        String correo=datos.correo().strip().toLowerCase(Locale.ROOT);
        String clave=datos.clave();
        if (!clave.equals(datos.confirmar()) || clave.getBytes(StandardCharsets.UTF_8).length>72
                || !clave.matches("(?s)(?=.*\\p{L})(?=.*[0-9])(?=.*[^\\p{L}0-9\\s]).{12,64}")) {
            throw error(HttpStatus.BAD_REQUEST,"La contraseña debe coincidir e incluir letras, números y caracteres especiales.");
        }
        try {
            base.sql("INSERT INTO cuentas(correo,clave_hash,rol,nombre,alias_publico) VALUES(:correo,:clave,:rol,:nombre,:alias)")
                .param("correo",correo).param("clave",codificador.encode(clave)).param("rol",datos.rol())
                .param("nombre",datos.nombre().strip()).param("alias",datos.nombre().strip().substring(0,Math.min(60,datos.nombre().strip().length())))
                .update();
        } catch (org.springframework.dao.DuplicateKeyException e) {
            throw error(HttpStatus.CONFLICT,"No fue posible crear la cuenta con esos datos.");
        }
    }

    Perfil perfil(String correo) {
        return base.sql("SELECT nombre,alias_publico AS alias,juegos,avatar,notificaciones FROM cuentas WHERE correo=:correo")
                .param("correo",correo).query(Perfil.class).optional()
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND,"Cuenta no disponible."));
    }

    void actualizar(String correo, Perfil datos) {
        base.sql("UPDATE cuentas SET nombre=:nombre,alias_publico=:alias,juegos=:juegos,avatar=:avatar,notificaciones=:notificaciones WHERE correo=:correo")
                .param("nombre",datos.nombre().strip()).param("alias",datos.alias().strip())
                .param("juegos",datos.juegos()==null?"":datos.juegos().strip()).param("avatar",datos.avatar())
                .param("notificaciones",Boolean.TRUE.equals(datos.notificaciones())).param("correo",correo).update();
    }

    List<Publicidad> avisos(String correo) {
        return base.sql("SELECT id,marca,mensaje,seccion,evento_id AS eventoId FROM avisos WHERE propietario=:correo ORDER BY id DESC")
                .param("correo",correo).query(Publicidad.class).list();
    }

    List<EventoDisponible> eventos() {
        return base.sql("SELECT id,nombre FROM eventos ORDER BY fecha DESC LIMIT 100").query(EventoDisponible.class).list();
    }

    void crearAviso(String correo, Aviso datos) {
        Long evento=eventoSeleccionado(datos);
        base.sql("INSERT INTO avisos(marca,mensaje,propietario,seccion,evento_id) VALUES(:marca,:mensaje,:correo,:seccion,:evento)")
            .param("marca",datos.marca().strip()).param("mensaje",datos.mensaje().strip()).param("correo",correo)
            .param("seccion",datos.seccion()).param("evento",evento,java.sql.Types.BIGINT).update();
    }

    void editarAviso(String correo,long id,Aviso datos) {
        Long evento=eventoSeleccionado(datos);
        int actualizado=base.sql("UPDATE avisos SET marca=:marca,mensaje=:mensaje,seccion=:seccion,evento_id=:evento WHERE id=:id AND propietario=:correo")
            .param("marca",datos.marca().strip()).param("mensaje",datos.mensaje().strip()).param("seccion",datos.seccion())
            .param("evento",evento,java.sql.Types.BIGINT).param("id",id).param("correo",correo).update();
        if (actualizado==0) throw error(HttpStatus.NOT_FOUND,"Aviso no disponible.");
    }

    void eliminarAviso(String correo,long id) {
        if(base.sql("DELETE FROM avisos WHERE id=:id AND propietario=:correo")
                .param("id",id).param("correo",correo).update()==0) {
            throw error(HttpStatus.NOT_FOUND,"Aviso no disponible.");
        }
    }

    private Long eventoSeleccionado(Aviso datos) {
        if (!"EVENTO".equals(datos.seccion())) return null;
        if (datos.eventoId()==null || base.sql("SELECT COUNT(*) FROM eventos WHERE id=:id")
                .param("id",datos.eventoId()).query(Integer.class).single()==0) {
            throw error(HttpStatus.BAD_REQUEST,"Selecciona un evento disponible.");
        }
        return datos.eventoId();
    }

    private ResponseStatusException error(HttpStatus estado,String mensaje) {
        return new ResponseStatusException(estado,mensaje);
    }
}
