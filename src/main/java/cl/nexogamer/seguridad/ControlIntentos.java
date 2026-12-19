package cl.nexogamer.seguridad;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

final class ControlIntentos implements AuthenticationManager {
    private static final int LIMITE = 5;
    private static final int MAXIMO_CUENTAS = 10000;
    private static final Duration VENTANA = Duration.ofMinutes(10);
    private final AuthenticationManager delegado;
    private final Clock reloj;
    private final Map<String,Fallos> intentos = new LinkedHashMap<>();

    ControlIntentos(AuthenticationManager delegado, Clock reloj) {
        this.delegado=delegado;
        this.reloj=reloj;
    }

    @Override
    public Authentication authenticate(Authentication autenticacion) throws AuthenticationException {
        String cuenta=autenticacion.getName().strip().toLowerCase(Locale.ROOT);
        if (cuenta.length()>160 || String.valueOf(autenticacion.getCredentials()).getBytes(StandardCharsets.UTF_8).length>72) {
            throw new BadCredentialsException("Credenciales incorrectas");
        }
        comprobar(cuenta);
        try {
            Authentication resultado=delegado.authenticate(autenticacion);
            synchronized(this) { intentos.remove(cuenta); }
            return resultado;
        } catch (AuthenticationException fallo) {
            registrar(cuenta);
            throw new BadCredentialsException("Credenciales incorrectas");
        }
    }

    private synchronized void comprobar(String cuenta) {
        limpiar();
        Fallos registro=intentos.get(cuenta);
        if (registro!=null && registro.cantidad()>=LIMITE) {
            throw new BadCredentialsException("Credenciales incorrectas");
        }
    }

    private synchronized void registrar(String cuenta) {
        limpiar();
        if (!intentos.containsKey(cuenta) && intentos.size()>=MAXIMO_CUENTAS) {
            intentos.remove(intentos.keySet().iterator().next());
        }
        intentos.compute(cuenta,(llave,anterior) -> anterior==null
                ? new Fallos(1,reloj.instant().plus(VENTANA)) : new Fallos(anterior.cantidad()+1,anterior.hasta()));
    }

    private void limpiar() {
        Instant ahora=reloj.instant();
        intentos.entrySet().removeIf(entrada -> !entrada.getValue().hasta().isAfter(ahora));
    }

    private record Fallos(int cantidad,Instant hasta) {}
}
