package reserva.cl.eva2.controller;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import reserva.cl.eva2.model.AppUser;
import reserva.cl.eva2.model.Cliente;
import reserva.cl.eva2.repository.AppUserRepository;
import reserva.cl.eva2.repository.ClienteRepository;

@Controller
/**
 * Controlador responsable del registro y autenticación de usuarios.
 *
 * Proporciona un formulario de registro que crea tanto la entidad `Cliente`
 * (perfil) como el `AppUser` (credenciales). También expone la vista de
 * login. Los mensajes de éxito/error se envían mediante `RedirectAttributes`.
 */
public class AuthController {

    private final AppUserRepository userRepository;
    private final ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(AppUserRepository userRepository, ClienteRepository clienteRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.clienteRepository = clienteRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("registration", new RegistrationForm());
        return "register";
    }

    @PostMapping("/register")
    public String registerSubmit(@ModelAttribute RegistrationForm registration, RedirectAttributes ra) {
        if (userRepository.findByUsername(registration.getUsername()).isPresent()) {
            ra.addFlashAttribute("error", "El usuario ya existe");
            return "redirect:/register";
        }
    // create a Cliente linked by email (use username as email)
    Cliente c = new Cliente();
    c.setNombre(registration.getNombre());
    c.setEmail(registration.getUsername());
    c.setTelefono(registration.getTelefono());
    clienteRepository.save(c);

    AppUser u = new AppUser();
    u.setUsername(registration.getUsername());
    u.setPassword(passwordEncoder.encode(registration.getPassword()));
    u.setRole("ROLE_USER");
    // link the created Cliente to AppUser for easier lookups
    u.setCliente(c);
    userRepository.save(u);

        ra.addFlashAttribute("success", "Registro exitoso. Ahora puede iniciar sesión.");
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    public static class RegistrationForm {
        private String username;
        private String password;
        private String nombre;
        private String telefono;

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getTelefono() { return telefono; }
        public void setTelefono(String telefono) { this.telefono = telefono; }
    }
}
