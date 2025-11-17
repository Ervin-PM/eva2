package reserva.cl.eva2.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import reserva.cl.eva2.repository.MesaRepository;
import reserva.cl.eva2.repository.AppUserRepository;


@Controller
public class AdminController {

    private final MesaRepository mesaRepository;
    private final AppUserRepository appUserRepository;

    public AdminController(MesaRepository mesaRepository, AppUserRepository appUserRepository) {
        this.mesaRepository = mesaRepository;
        this.appUserRepository = appUserRepository;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin")
    public String adminHome(Model model) {
        // Provide the list of mesas so the admin panel can render them immediately
        model.addAttribute("mesas", mesaRepository.findAll());
        // also include users so the admin dashboard can show them without needing to go to /admin/users
        model.addAttribute("users", appUserRepository.findAll());
        return "admin";
    }

}
