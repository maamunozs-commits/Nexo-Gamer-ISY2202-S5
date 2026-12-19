package cl.nexogamer.seguridad;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

final class ValidacionToken implements OAuth2TokenValidator<Jwt> {
    static final long MAXIMO_RENOVACION = 3600;
    private final RepositorioCuentas cuentas;
    ValidacionToken(RepositorioCuentas cuentas) { this.cuentas=cuentas; }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        var inicio=token.getIssuedAt();
        var fin=token.getExpiresAt();
        var autenticado=fechaAutenticacion(token);
        if (inicio==null || fin==null || autenticado==null || token.getNotBefore()==null
                || !fin.isAfter(inicio) || Duration.between(inicio,fin).getSeconds()>900
                || autenticado.isAfter(inicio) || !Instant.now().isBefore(autenticado.plusSeconds(MAXIMO_RENOVACION))) {
            return fallo();
        }
        String sujeto=token.getSubject();
        return sujeto != null && cuentas.findById(sujeto)
                .map(cuenta -> List.of(cuenta.rol()).equals(token.getClaimAsStringList("roles")))
                .orElse(false) ? OAuth2TokenValidatorResult.success() : fallo();
    }

    static Instant fechaAutenticacion(Jwt token) {
        Object dato=token.getClaim("auth_time");
        if (dato instanceof Instant fecha) return fecha;
        if (dato instanceof Number numero) {
            try { return Instant.ofEpochSecond(numero.longValue()); }
            catch (java.time.DateTimeException e) { return null; }
        }
        return null;
    }

    private OAuth2TokenValidatorResult fallo() {
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token","Token inválido",null));
    }
}
