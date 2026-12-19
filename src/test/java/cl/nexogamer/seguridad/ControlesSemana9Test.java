package cl.nexogamer.seguridad;

import cl.nexogamer.NexoPruebas;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZoneId;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.*;

@NexoPruebas
class ControlesSemana9Test {
    @Autowired MockMvc api;
    @Autowired ObjectMapper json;
    @Autowired RepositorioCuentas cuentas;

    @Test void limitaIntentosYLongitudEnAmbasInterfaces() {
        var instante=Instant.parse("2026-12-19T10:00:00Z");
        var reloj=new Clock() {
            Instant tiempo=instante;
            public ZoneId getZone(){return ZoneOffset.UTC;}
            public Clock withZone(ZoneId zona){return this;}
            public Instant instant(){return tiempo;}
        };
        var delegado=mock(org.springframework.security.authentication.AuthenticationManager.class);
        var autenticacion=UsernamePasswordAuthenticationToken.unauthenticated("prueba@test.cl","incorrecta");
        when(delegado.authenticate(autenticacion)).thenThrow(new BadCredentialsException("no"));
        var control=new ControlIntentos(delegado,reloj);
        for(int i=0;i<6;i++) assertThatThrownBy(() -> control.authenticate(autenticacion)).isInstanceOf(BadCredentialsException.class);
        verify(delegado,times(5)).authenticate(autenticacion);
        assertThatThrownBy(() -> control.authenticate(UsernamePasswordAuthenticationToken.unauthenticated("otra@test.cl","á".repeat(40))))
            .isInstanceOf(BadCredentialsException.class);
        assertThatThrownBy(() -> control.authenticate(UsernamePasswordAuthenticationToken.unauthenticated("a".repeat(161),"clave")))
            .isInstanceOf(BadCredentialsException.class);
        reloj.tiempo=instante.plus(Duration.ofMinutes(11));
        when(delegado.authenticate(autenticacion)).thenReturn(autenticacion);
        assertThat(control.authenticate(autenticacion)).isEqualTo(autenticacion);
    }

    @Test void verificaClaimsObligatoriasYRolActual() {
        var ahora=Instant.now();
        var validator=new ValidacionToken(cuentas);
        var builder=Jwt.withTokenValue("prueba").header("alg","HS256").subject("jugador@nexogamer.test");
        var ok=builder.issuedAt(ahora).expiresAt(ahora.plusSeconds(900)).notBefore(ahora)
                .claim("auth_time",ahora).claim("roles",List.of("JUGADOR")).build();
        assertThat(validator.validate(ok).hasErrors()).isFalse();
        assertThat(validator.validate(builder.claim("roles",List.of("ORGANIZADOR")).build()).hasErrors()).isTrue();
        assertThat(validator.validate(builder.subject("noexiste@test.cl").claim("roles",List.of("JUGADOR")).build()).hasErrors()).isTrue();
        assertThat(validator.validate(builder.subject("jugador@nexogamer.test").claim("auth_time",ahora.minusSeconds(7200)).build()).hasErrors()).isTrue();
        assertThat(validator.validate(builder.claim("auth_time",ahora).expiresAt(ahora.plusSeconds(901)).build()).hasErrors()).isTrue();
        assertThat(validator.validate(Jwt.withTokenValue("omitida").header("alg","HS256").claim("roles",List.of("JUGADOR")).build()).hasErrors()).isTrue();
    }

    @Test void renuevaTokenRealYRechazaAccesoAnonimo() throws Exception {
        var login=api.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("correo","jugador@nexogamer.test","clave","NexoDemo!27A"))))
                .andExpect(status().isOk()).andReturn();
        var token=json.readTree(login.getResponse().getContentAsString()).get("token").asText();
        api.perform(post("/api/renovar")).andExpect(status().isUnauthorized());
        var nuevo=api.perform(post("/api/renovar").header("Authorization","Bearer "+token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.expiraEn").value(900)).andReturn();
        api.perform(get("/api/eventos/1").header("Authorization","Bearer "+json.readTree(nuevo.getResponse().getContentAsString()).get("token").asText()))
            .andExpect(status().isOk());
    }
}
