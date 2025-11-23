package reserva.cl.eva2.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import reserva.cl.eva2.model.AppUser;
import reserva.cl.eva2.repository.AppUserRepository;
import reserva.cl.eva2.repository.ClienteRepository;
import reserva.cl.eva2.model.Cliente;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

@Controller
@RequestMapping("/admin/users")
/**
 * Controlador para que el administrador gestione usuarios de la aplicación.
 *
 * Permite listar, crear, editar y eliminar `AppUser`. También crea/actualiza
 * la entidad `Cliente` asociada cuando se proporciona información de perfil.
 * Las validaciones y mensajes están pensados para ser claros para un
 * administrador que gestiona cuentas desde la UI.
 */
public class AdminUserController {

    private static final Logger log = LoggerFactory.getLogger(AdminUserController.class);

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final ClienteRepository clienteRepository;

    public AdminUserController(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder, ClienteRepository clienteRepository) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.clienteRepository = clienteRepository;
    }

    @GetMapping
    public String listUsers(Model model) {
        List<AppUser> users = appUserRepository.findAll();
        model.addAttribute("users", users);
        return "admin/users";
    }

    @GetMapping("/nueva")
    public String newUserForm(Model model) {
        AppUser u = new AppUser();
        // ensure nested cliente exists for form binding
        u.setCliente(new Cliente());
        model.addAttribute("user", u);
        return "admin/userForm";
    }

    @GetMapping("/{id}/edit")
    public String editUserForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        var opt = appUserRepository.findById(id);
        if (opt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Usuario no encontrado");
            return "redirect:/admin";
        }
        AppUser u = opt.get();
        // Avoid exposing the hashed password in the form
        u.setPassword("");
        if (u.getCliente() == null) u.setCliente(new Cliente());
        model.addAttribute("user", u);
        return "admin/userForm";
    }

    @PostMapping("/save")
    public String saveUser(@ModelAttribute("user") @jakarta.validation.Valid AppUser formUser,
                           org.springframework.validation.BindingResult bindingResult,
                           @org.springframework.web.bind.annotation.RequestParam(required = false) String nombre,
                           @org.springframework.web.bind.annotation.RequestParam(required = false) String telefono,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        try {
            // when creating, password required
            if (formUser.getId() == null && !StringUtils.hasText(formUser.getPassword())) {
                bindingResult.rejectValue("password", "required", "La contraseña es obligatoria");
            }

            // check uniqueness of username (after @Valid has checked format/notblank)
            var byName = appUserRepository.findByUsername(formUser.getUsername());
            if (formUser.getId() == null) {
                if (byName.isPresent()) {
                    bindingResult.rejectValue("username", "exists", "El nombre de usuario ya existe");
                }
            } else {
                if (byName.isPresent() && !byName.get().getId().equals(formUser.getId())) {
                    bindingResult.rejectValue("username", "exists", "El nombre de usuario ya existe");
                }
            }

            if (bindingResult.hasErrors()) {
                // ensure nested cliente exists for form binding
                if (formUser.getCliente() == null) formUser.setCliente(new Cliente(nombre != null ? nombre : "", formUser.getUsername(), telefono != null ? telefono : ""));
                model.addAttribute("user", formUser);
                return "admin/userForm";
            }

            if (formUser.getId() != null) {
                var opt = appUserRepository.findById(formUser.getId());
                if (opt.isEmpty()) {
                    redirectAttributes.addFlashAttribute("error", "Usuario no encontrado");
                    return "redirect:/admin";
                }
                AppUser existing = opt.get();
                existing.setUsername(formUser.getUsername());
                if (StringUtils.hasText(formUser.getPassword())) {
                    existing.setPassword(passwordEncoder.encode(formUser.getPassword()));
                }
                existing.setRole(formUser.getRole());
                // update or create linked Cliente from bound form fields (prefer nested binding over RequestParam)
                String nombreVal = null;
                String telefonoVal = null;
                if (formUser.getCliente() != null) {
                    nombreVal = formUser.getCliente().getNombre();
                    telefonoVal = formUser.getCliente().getTelefono();
                }
                if (existing.getCliente() != null) {
                    Cliente c = existing.getCliente();
                    if (StringUtils.hasText(nombreVal)) {
                        c.setNombre(nombreVal);
                    } else if (nombre != null) {
                        // fallback to RequestParam if present
                        c.setNombre(nombre);
                    }
                    if (StringUtils.hasText(telefonoVal)) {
                        c.setTelefono(telefonoVal);
                    } else if (telefono != null) {
                        c.setTelefono(telefono);
                    }
                    c.setEmail(existing.getUsername());
                    clienteRepository.save(c);
                } else if (StringUtils.hasText(nombreVal) || StringUtils.hasText(telefonoVal) || StringUtils.hasText(nombre) || StringUtils.hasText(telefono)) {
                    Cliente c = new Cliente();
                    c.setNombre(StringUtils.hasText(nombreVal) ? nombreVal : (nombre != null ? nombre : ""));
                    c.setTelefono(StringUtils.hasText(telefonoVal) ? telefonoVal : (telefono != null ? telefono : ""));
                    c.setEmail(existing.getUsername());
                    clienteRepository.save(c);
                    existing.setCliente(c);
                }
                appUserRepository.save(existing);
                redirectAttributes.addFlashAttribute("success", "Usuario actualizado");
            } else {
                // create new
                // prefer nested bound cliente fields if present
                String nombreVal = null;
                String telefonoVal = null;
                if (formUser.getCliente() != null) {
                    nombreVal = formUser.getCliente().getNombre();
                    telefonoVal = formUser.getCliente().getTelefono();
                }
                if (appUserRepository.findByUsername(formUser.getUsername()).isPresent()) {
                    redirectAttributes.addFlashAttribute("error", "El nombre de usuario ya existe");
                    return "redirect:/admin/users/nueva";
                }
                // ensure role is set (default ROLE_USER)
                if (!StringUtils.hasText(formUser.getRole())) {
                    formUser.setRole("ROLE_USER");
                }
                // now create linked Cliente from nombre/telefono and link to user
                Cliente cliente = new Cliente();
                String finalName = StringUtils.hasText(nombreVal) ? nombreVal : (StringUtils.hasText(nombre) ? nombre : deriveNameFromEmail(formUser.getUsername()));
                cliente.setNombre(finalName);
                cliente.setTelefono(StringUtils.hasText(telefonoVal) ? telefonoVal : (StringUtils.hasText(telefono) ? telefono : ""));
                cliente.setEmail(formUser.getUsername());
                clienteRepository.save(cliente);

                formUser.setPassword(passwordEncoder.encode(formUser.getPassword()));
                formUser.setCliente(cliente);
                appUserRepository.save(formUser);
                redirectAttributes.addFlashAttribute("success", "Usuario creado");
            }
        } catch (Exception e) {
            log.error("Error saving user: {}", e.getMessage(), e);
            redirectAttributes.addFlashAttribute("error", "Error al guardar el usuario: " + (e.getMessage() != null ? e.getMessage() : "error inesperado"));
        }
        return "redirect:/admin/users";
    }

    private String deriveNameFromEmail(String email) {
        if (!StringUtils.hasText(email)) return "";
        int at = email.indexOf('@');
        String namePart = at > 0 ? email.substring(0, at) : email;
        // replace dots and underscores with spaces and capitalize words
        String[] parts = namePart.replaceAll("[._]+", " ").split(" ");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!StringUtils.hasText(p)) continue;
            sb.append(Character.toUpperCase(p.charAt(0)));
            if (p.length() > 1) sb.append(p.substring(1).toLowerCase());
            sb.append(' ');
        }
        return sb.toString().trim();
    }

    @PostMapping("/{id}/delete")
    public String deleteUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        var opt = appUserRepository.findById(id);
        if (opt.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Usuario no encontrado");
            return "redirect:/admin";
        }
        AppUser target = opt.get();

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String current = auth != null ? auth.getName() : null;
        if (current != null && current.equals(target.getUsername())) {
            redirectAttributes.addFlashAttribute("error", "No puedes eliminar el usuario actualmente autenticado");
            return "redirect:/admin";
        }

        // ensure at least one admin remains
        long adminCount = appUserRepository.findAll().stream().filter(u -> "ROLE_ADMIN".equals(u.getRole())).count();
        if ("ROLE_ADMIN".equals(target.getRole()) && adminCount <= 1) {
            redirectAttributes.addFlashAttribute("error", "No se puede eliminar el último administrador");
            return "redirect:/admin";
        }

        appUserRepository.delete(target);
        redirectAttributes.addFlashAttribute("success", "Usuario eliminado");
        return "redirect:/admin";
    }

}
