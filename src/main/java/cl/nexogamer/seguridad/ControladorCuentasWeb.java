package cl.nexogamer.seguridad;

import cl.nexogamer.seguridad.DatosCuenta.*;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
class ControladorCuentasWeb {
    private final ServicioCuentas cuentas;
    ControladorCuentasWeb(ServicioCuentas cuentas) { this.cuentas=cuentas; }

    @GetMapping("/eventos/registro")
    String registro(Model modelo) {
        modelo.addAttribute("datos",new Registro("","","","","JUGADOR"));
        return "registro";
    }

    @PostMapping("/eventos/registro")
    String registrar(@Valid @ModelAttribute("datos") Registro datos, BindingResult errores, Model modelo) {
        if (errores.hasErrors()) return "registro";
        try {
            cuentas.registrar(datos);
            return "redirect:/eventos/acceso?registrado";
        } catch (ResponseStatusException e) {
            modelo.addAttribute("aviso",e.getReason());
            return "registro";
        }
    }

    @GetMapping("/eventos/perfil")
    String perfil(Principal principal, Model modelo) {
        modelo.addAttribute("datos",cuentas.perfil(principal.getName()));
        return "perfil";
    }

    @PostMapping("/eventos/perfil")
    String actualizar(Principal principal,@Valid @ModelAttribute("datos") Perfil datos,BindingResult errores) {
        if (errores.hasErrors()) return "perfil";
        cuentas.actualizar(principal.getName(),datos);
        return "redirect:/eventos/perfil?guardado";
    }

    @GetMapping("/eventos/empresa")
    String empresa(Principal principal,Model modelo) {
        cargarEmpresa(principal,modelo);
        return "empresa";
    }

    private void cargarEmpresa(Principal principal,Model modelo) {
        modelo.addAttribute("datos",new Aviso("","","INICIO",null));
        modelo.addAttribute("avisos",cuentas.avisos(principal.getName()));
        modelo.addAttribute("eventos",cuentas.eventos());
    }

    @PostMapping("/eventos/empresa")
    String crear(Principal principal,@Valid @ModelAttribute("datos") Aviso datos,BindingResult errores,Model modelo) {
        if (errores.hasErrors()) {
            modelo.addAttribute("avisos",cuentas.avisos(principal.getName()));
            modelo.addAttribute("eventos",cuentas.eventos());
            return "empresa";
        }
        try {
            cuentas.crearAviso(principal.getName(),datos);
            return "redirect:/eventos/empresa";
        } catch (ResponseStatusException e) {
            modelo.addAttribute("aviso",e.getReason());
            cargarEmpresa(principal,modelo);
            return "empresa";
        }
    }

    @PostMapping("/eventos/empresa/{id}/editar")
    String editar(Principal principal,@PathVariable long id,@Valid @ModelAttribute Aviso datos,BindingResult errores) {
        if(errores.hasErrors()) throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Revisa los datos.");
        cuentas.editarAviso(principal.getName(),id,datos);
        return "redirect:/eventos/empresa";
    }

    @PostMapping("/eventos/empresa/{id}/eliminar")
    String eliminar(Principal principal,@PathVariable long id) {
        cuentas.eliminarAviso(principal.getName(),id);
        return "redirect:/eventos/empresa";
    }
}
