package reserva.cl.eva2.controller;

import org.springframework.stereotype.Controller;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import reserva.cl.eva2.model.Mesa;
import reserva.cl.eva2.repository.MesaRepository;
import reserva.cl.eva2.repository.ReservaRepository;

@Controller
/**
 * Controlador para operaciones sobre mesas (creación, listado y eliminación).
 *
 * Solo los administradores pueden crear o eliminar mesas; la vista de
 * administración muestra las mesas disponibles para gestión.
 */
public class MesaController {

    private final MesaRepository mesaRepository;
    private final ReservaRepository reservaRepository;

    public MesaController(MesaRepository mesaRepository, ReservaRepository reservaRepository) {
        this.mesaRepository = mesaRepository;
        this.reservaRepository = reservaRepository;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/mesas/nueva")
    public String nuevaMesaForm(Model model) {
        model.addAttribute("mesa", new Mesa());
        return "nuevaMesa";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/mesas")
    public String crearMesa(Mesa mesa, Model model) {
        // Simple save; validation could be added
        mesaRepository.save(mesa);
        return "redirect:/admin/mesas";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/mesas")
    public String listarMesasAdmin(Model model) {
        model.addAttribute("mesas", mesaRepository.findAll());
        return "admin";
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/mesas/{id}/eliminar")
    public String eliminarMesa(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        return mesaRepository.findById(id).map(mesa -> {
            var reservas = reservaRepository.findByMesa(mesa);
            if (reservas != null && !reservas.isEmpty()) {
                redirectAttributes.addFlashAttribute("error", "No se puede eliminar la mesa porque tiene reservas asociadas");
                return "redirect:/admin/mesas";
            }
            mesaRepository.delete(mesa);
            redirectAttributes.addFlashAttribute("success", "Mesa eliminada");
            return "redirect:/admin/mesas";
        }).orElseGet(() -> {
            redirectAttributes.addFlashAttribute("error", "Mesa no encontrada");
            return "redirect:/admin/mesas";
        });
    }

}
