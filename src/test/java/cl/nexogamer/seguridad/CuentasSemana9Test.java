package cl.nexogamer.seguridad;

import cl.nexogamer.NexoPruebas;
import cl.nexogamer.seguridad.DatosCuenta.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@NexoPruebas
class CuentasSemana9Test {
    @Autowired MockMvc web;
    @Autowired ServicioCuentas cuentas;
    @Autowired RepositorioCuentas repositorio;
    @Autowired PasswordEncoder codificador;
    @Autowired JdbcClient base;
    @Autowired jakarta.persistence.EntityManager entidades;

    private static final String CORREO="empresa-s9@nexogamer.test";
    private static final String CLAVE="EmpresaSegura2026!";
    private Registro registro(String correo,String rol) {
        return new Registro("Empresa de prueba",correo,CLAVE,CLAVE,rol);
    }

    @Test void registroPerfilYValidaciones() throws Exception {
        web.perform(get("/eventos/registro")).andExpect(status().isOk()).andExpect(view().name("registro"));
        web.perform(post("/eventos/registro").with(csrf()).param("nombre","").param("correo","correo").param("clave","123"))
            .andExpect(view().name("registro"));
        web.perform(post("/eventos/registro").with(csrf()).param("nombre","Empresa").param("correo",CORREO)
                .param("clave",CLAVE).param("confirmar","Otro2026Seguro!").param("rol","EMPRESA"))
            .andExpect(view().name("registro"));
        web.perform(post("/eventos/registro").with(csrf()).param("nombre","Empresa").param("correo",CORREO)
                .param("clave",CLAVE).param("confirmar",CLAVE).param("rol","EMPRESA"))
            .andExpect(redirectedUrl("/eventos/acceso?registrado"));
        assertThat(codificador.matches(CLAVE,repositorio.findById(CORREO).orElseThrow().claveHash())).isTrue();
        assertThatThrownBy(() -> cuentas.registrar(registro(CORREO,"EMPRESA"))).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> cuentas.registrar(new Registro("Prueba","otro@test.cl","a".repeat(12),"a".repeat(12),"JUGADOR")))
            .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> cuentas.registrar(new Registro("Prueba","otro@test.cl","á".repeat(40),"á".repeat(40),"JUGADOR")))
            .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> cuentas.perfil("inexistente@test.cl")).isInstanceOf(ResponseStatusException.class);
        web.perform(get("/eventos/perfil")).andExpect(status().is3xxRedirection());
        web.perform(get("/eventos/perfil").with(user(CORREO).roles("EMPRESA"))).andExpect(status().isOk());
        web.perform(post("/eventos/perfil").with(user(CORREO).roles("EMPRESA")).with(csrf())
                .param("nombre","").param("alias","").param("avatar","externo"))
            .andExpect(view().name("perfil"));
        web.perform(post("/eventos/perfil").with(user(CORREO).roles("EMPRESA")).with(csrf())
                .param("nombre","Nombre actualizado").param("alias","Empresa pública").param("juegos","Valorant")
                .param("avatar","arena.jpg").param("notificaciones","true"))
            .andExpect(redirectedUrl("/eventos/perfil?guardado"));
        assertThat(cuentas.perfil(CORREO).alias()).isEqualTo("Empresa pública");
        assertThat(cuentas.perfil(CORREO).notificaciones()).isTrue();
        cuentas.actualizar(CORREO,new Perfil("Nombre","Alias",null,"marca.svg",false));
        assertThat(cuentas.perfil(CORREO).juegos()).isEmpty();
    }

    @Test void empresaGestionaSoloSusAvisos() throws Exception {
        cuentas.registrar(registro(CORREO,"EMPRESA"));
        web.perform(get("/eventos/empresa").with(user("jugador@nexogamer.test").roles("JUGADOR")))
            .andExpect(status().isForbidden());
        web.perform(get("/eventos/empresa").with(user(CORREO).roles("EMPRESA"))).andExpect(status().isOk());
        web.perform(post("/eventos/empresa").with(user(CORREO).roles("EMPRESA")).with(csrf())
                .param("marca","").param("mensaje","").param("seccion","X")).andExpect(view().name("empresa"));
        web.perform(post("/eventos/empresa").with(user(CORREO).roles("EMPRESA")).with(csrf())
                .param("marca","Juego").param("mensaje","Oferta").param("seccion","EVENTO"))
            .andExpect(view().name("empresa"));
        assertThatThrownBy(() -> cuentas.crearAviso(CORREO,new Aviso("Marca","Mensaje","EVENTO",99999L)))
            .isInstanceOf(ResponseStatusException.class);
        web.perform(post("/eventos/empresa").with(user(CORREO).roles("EMPRESA")).with(csrf())
                .param("marca","Juego").param("mensaje","Oferta").param("seccion","EVENTO").param("eventoId","1"))
            .andExpect(redirectedUrl("/eventos/empresa"));
        long id=cuentas.avisos(CORREO).getFirst().id();
        web.perform(get("/eventos/1").with(user("jugador@nexogamer.test").roles("JUGADOR")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Oferta")));
        web.perform(post("/eventos/empresa/"+id+"/editar").with(user(CORREO).roles("EMPRESA")).with(csrf())
                .param("marca","Juego").param("mensaje","Editado").param("seccion","CATALOGO"))
            .andExpect(redirectedUrl("/eventos/empresa"));
        assertThat(cuentas.avisos(CORREO).getFirst().mensaje()).isEqualTo("Editado");
        entidades.clear();
        web.perform(get("/eventos/buscar")).andExpect(content().string(org.hamcrest.Matchers.containsString("Editado")));
        assertThatThrownBy(() -> cuentas.editarAviso("otro@test.cl",id,new Aviso("X","X","INICIO",null)))
            .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> cuentas.eliminarAviso("otro@test.cl",id)).isInstanceOf(ResponseStatusException.class);
        web.perform(post("/eventos/empresa/"+id+"/editar").with(user(CORREO).roles("EMPRESA")).with(csrf())
                .param("marca","").param("mensaje","").param("seccion","X")).andExpect(status().isBadRequest());
        web.perform(post("/eventos/empresa/"+id+"/eliminar").with(user(CORREO).roles("EMPRESA")).with(csrf()))
            .andExpect(redirectedUrl("/eventos/empresa"));
        assertThat(cuentas.avisos(CORREO)).isEmpty();
    }

    @Test void perfilNoSeExponeSinSesion() throws Exception {
        web.perform(get("/eventos/perfil")).andExpect(status().is3xxRedirection());
        web.perform(post("/eventos/perfil").with(user("jugador@nexogamer.test").roles("JUGADOR")))
            .andExpect(status().isForbidden());
    }
}
