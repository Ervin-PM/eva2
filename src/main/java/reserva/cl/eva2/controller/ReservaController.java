package reserva.cl.eva2.controller;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.util.StringUtils;
import java.time.format.DateTimeFormatter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import reserva.cl.eva2.model.Reserva;
import reserva.cl.eva2.dto.ReservaForm;
import reserva.cl.eva2.repository.ClienteRepository;
import reserva.cl.eva2.repository.MesaRepository;
import reserva.cl.eva2.service.ReservaService;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;

@Controller
/**
 * Controlador principal para la gestión de reservas desde la UI.
 *
 * Maneja listados públicos y privados de reservas, creación y edición de
 * reservas, cancelaciones y acciones relacionadas con el estado (ocupar,
 * liberar). Contiene lógica de seguridad mínima para evitar que un
 * usuario cree reservas a nombre de otro.
 */
public class ReservaController {

    private static final Logger log = LoggerFactory.getLogger(ReservaController.class);

    private final ReservaService reservaService;
    private final ClienteRepository clienteRepository;
    private final MesaRepository mesaRepository;
    private final reserva.cl.eva2.repository.AppUserRepository appUserRepository;

    public ReservaController(ReservaService reservaService, ClienteRepository clienteRepository, MesaRepository mesaRepository, reserva.cl.eva2.repository.AppUserRepository appUserRepository) {
        this.reservaService = reservaService;
        this.clienteRepository = clienteRepository;
        this.mesaRepository = mesaRepository;
        this.appUserRepository = appUserRepository;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("mesas", reservaService.listarMesas());
    // Si el usuario autenticado es admin, redirigir al panel de administración; si no, mostrar panel de usuario
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
            if (isAdmin) {
                return "redirect:/admin";
            }
        }
        return "user";
    }

    @GetMapping("/reservas")
    public String listarReservas(Model model) {
    // determinar si el usuario actual es admin; en caso contrario mostrar sólo las reservas del usuario
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = false;
        String username = null;
        if (auth != null && auth.isAuthenticated() && !(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)) {
            username = auth.getName();
            isAdmin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        }

        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("username", username);

        if (isAdmin) {
            model.addAttribute("reservas", reservaService.listarTodas());
        } else if (username != null) {
            reserva.cl.eva2.model.Cliente c = clienteRepository.findByEmail(username);
            if (c != null) model.addAttribute("reservas", reservaService.findByCliente(c));
            else model.addAttribute("reservas", java.util.Collections.emptyList());
        } else {
            model.addAttribute("reservas", java.util.Collections.emptyList());
        }
        return "reservas";
    }

    @GetMapping("/mis-reservas")
    public String listarMisReservas(Model model) {
    // Forzar el listado sólo de las reservas del usuario autenticado (incluso si es admin)
        org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        String username = null;
        if (auth != null && auth.isAuthenticated() && !(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)) {
            username = auth.getName();
        }

        if (username == null) {
            model.addAttribute("reservas", java.util.Collections.emptyList());
            return "reservas";
        }

        var optUser = appUserRepository.findByUsername(username);
        if (optUser.isPresent() && optUser.get().getCliente() != null) {
            reserva.cl.eva2.model.Cliente c = optUser.get().getCliente();
            java.util.List<reserva.cl.eva2.model.Reserva> list = reservaService.findByCliente(c);
            log.debug("Found {} reservas for AppUser.cliente id={}", list.size(), c.getId());
            model.addAttribute("reservas", list);
        } else {
            java.util.List<reserva.cl.eva2.model.Reserva> byEmail = reservaService.findByClienteEmail(username);
            if (byEmail != null && !byEmail.isEmpty()) {
                log.debug("Found {} reservas by cliente.email={}", byEmail.size(), username);
                model.addAttribute("reservas", byEmail);
                // intentar enlazar el AppUser con el registro de Cliente si es posible
                reserva.cl.eva2.model.Cliente found = clienteRepository.findByEmail(username);
                if (found != null && optUser.isPresent() && optUser.get().getCliente() == null) {
                    var u = optUser.get();
                    u.setCliente(found);
                    appUserRepository.save(u);
                }
            } else {
                model.addAttribute("reservas", java.util.Collections.emptyList());
            }
        }
        return "reservas";
    }

    @GetMapping("/reservas/nueva")
    public String nuevaReservaForm(Model model) {
        model.addAttribute("reservaForm", new ReservaForm());
        model.addAttribute("clientes", clienteRepository.findAll());
        model.addAttribute("mesas", mesaRepository.findAll());
        return "nuevaReserva";
    }
    @PostMapping("/reservas")
    public String crearReserva(@ModelAttribute("reservaForm") @jakarta.validation.Valid ReservaForm reservaForm,
                               org.springframework.validation.BindingResult bindingResult,
                               Model model,
                               org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("clientes", clienteRepository.findAll());
            model.addAttribute("mesas", mesaRepository.findAll());
            return "nuevaReserva";
        }

    // Mapear DTO a entidad
        Reserva reserva = new Reserva();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
        if (StringUtils.hasText(reservaForm.getFechaHoraStr())) {
            reserva.setFechaHora(LocalDateTime.parse(reservaForm.getFechaHoraStr(), fmt));
        }
        reserva.setNumeroPersonas(reservaForm.getNumeroPersonas());
        if (reservaForm.getClienteId() != null) clienteRepository.findById(reservaForm.getClienteId()).ifPresent(reserva::setCliente);
        if (reservaForm.getMesaId() != null) mesaRepository.findById(reservaForm.getMesaId()).ifPresent(reserva::setMesa);

        // If no cliente provided in form, try to assign the authenticated cliente automatically
        if (reserva.getCliente() == null) {
            org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)) {
                String username = auth.getName();
                if (username != null) {
                    // Prefer AppUser -> Cliente relation if present
                    reserva.cl.eva2.model.Cliente c = null;
                    var optUser = appUserRepository.findByUsername(username);
                    if (optUser.isPresent() && optUser.get().getCliente() != null) {
                        c = optUser.get().getCliente();
                    } else {
                        c = clienteRepository.findByEmail(username);
                    }
                    if (c != null) {
                        reserva.setCliente(c);
                    } else {
                        // If no Cliente exists for this authenticated user, create one automatically
                        String nombre = username;
                        int at = username.indexOf('@');
                        if (at > 0) nombre = username.substring(0, at).replace('.', ' ');
                        reserva.cl.eva2.model.Cliente nuevo = new reserva.cl.eva2.model.Cliente(nombre, username, "");
                        clienteRepository.save(nuevo);
                        // if there is an AppUser for this username, link the created Cliente
                        var optU = appUserRepository.findByUsername(username);
                        if (optU.isPresent()) {
                            var u = optU.get();
                            u.setCliente(nuevo);
                            appUserRepository.save(u);
                        }
                        reserva.setCliente(nuevo);
                    }
                }
            }
        }

        // Security: if the caller is an authenticated non-admin user, they must create a reservation only for themselves
        org.springframework.security.core.Authentication authCheck = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        boolean callerIsAdmin = false;
        String callerUsername = null;
        if (authCheck != null && authCheck.isAuthenticated() && !(authCheck instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)) {
            callerUsername = authCheck.getName();
            callerIsAdmin = authCheck.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        }
        if (!callerIsAdmin && callerUsername != null) {
            var optUser = appUserRepository.findByUsername(callerUsername);
            if (optUser.isPresent()) {
                var callerCliente = optUser.get().getCliente();
                if (callerCliente != null && reserva.getCliente() != null && !callerCliente.getId().equals(reserva.getCliente().getId())) {
                    bindingResult.rejectValue("clienteId", "forbidden", "No puedes reservar a nombre de otro usuario");
                    model.addAttribute("clientes", clienteRepository.findAll());
                    model.addAttribute("mesas", mesaRepository.findAll());
                    return "nuevaReserva";
                }
                // if caller has no linked cliente but form assigned another cliente, disallow
                if (callerCliente == null && reserva.getCliente() != null) {
                    bindingResult.rejectValue("clienteId", "forbidden", "No puedes reservar a nombre de otro usuario");
                    model.addAttribute("clientes", clienteRepository.findAll());
                    model.addAttribute("mesas", mesaRepository.findAll());
                    return "nuevaReserva";
                }
            }
        }

        // Verificar capacidad de la mesa
        if (reserva.getMesa() != null) {
            Integer capacidad = reserva.getMesa().getCapacidad();
            if (reserva.getNumeroPersonas() != null && capacidad != null && reserva.getNumeroPersonas() > capacidad) {
                bindingResult.rejectValue("numeroPersonas", "capacity", "El número de personas excede la capacidad de la mesa");
                model.addAttribute("clientes", clienteRepository.findAll());
                model.addAttribute("mesas", mesaRepository.findAll());
                return "nuevaReserva";
            }
        }

        // Verificar conflicto de reservas y dar información del conflicto (si existe)
        java.util.Optional<Reserva> conflicto = reservaService.encontrarConflicto(reserva);
        if (conflicto.isPresent()) {
            Reserva c = conflicto.get();
            String who = c.getCliente() != null ? c.getCliente().getNombre() : "otro cliente";
            String when = c.getFechaHora() != null ? c.getFechaHora().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) : "(hora desconocida)";
            bindingResult.rejectValue("mesaId", "conflict", "La mesa ya está reservada en ese horario por " + who + " (" + when + ")");
            model.addAttribute("clientes", clienteRepository.findAll());
            model.addAttribute("mesas", mesaRepository.findAll());
            return "nuevaReserva";
        }

    reservaService.guardar(reserva);
    redirectAttributes.addFlashAttribute("success", "Reserva creada con éxito");
    // After creating a reservation, send the user to their reservations for immediate feedback
    return "redirect:/mis-reservas";
    }

    @GetMapping("/reservas/{id}/editar")
    public String editarReservaForm(@PathVariable Long id, Model model) {
        Reserva r = reservaService.findById(id).orElse(new Reserva());
        // map entity -> form
        ReservaForm form = new ReservaForm();
        form.setId(r.getId());
        if (r.getCliente() != null) form.setClienteId(r.getCliente().getId());
        if (r.getMesa() != null) form.setMesaId(r.getMesa().getId());
        if (r.getFechaHora() != null) form.setFechaHoraStr(r.getFechaHora().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
        form.setNumeroPersonas(r.getNumeroPersonas());
        model.addAttribute("reservaForm", form);
        model.addAttribute("clientes", clienteRepository.findAll());
        model.addAttribute("mesas", mesaRepository.findAll());
        return "editarReserva";
    }
    @PostMapping("/reservas/{id}")
    public String actualizarReserva(@PathVariable Long id,
                                    @ModelAttribute("reservaForm") @jakarta.validation.Valid ReservaForm reservaForm,
                                    org.springframework.validation.BindingResult bindingResult,
                                    Model model,
                                    org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        Reserva res = reservaService.findById(id).orElse(null);
        if (res == null) {
            redirectAttributes.addFlashAttribute("error", "Reserva no encontrada");
            return "redirect:/reservas";
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("clientes", clienteRepository.findAll());
            model.addAttribute("mesas", mesaRepository.findAll());
            return "editarReserva";
        }

        // Mapear form -> entidad
    if (reservaForm.getClienteId() != null) clienteRepository.findById(java.util.Optional.ofNullable(reservaForm.getClienteId()).orElse(null)).ifPresent(res::setCliente);
        else {
            // preserve or assign cliente from authenticated user if none provided
            if (res.getCliente() == null) {
                org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
                if (auth != null && auth.isAuthenticated() && !(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)) {
                    String username = auth.getName();
                    if (username != null) {
                        reserva.cl.eva2.model.Cliente c = null;
                        var optUser = appUserRepository.findByUsername(username);
                        if (optUser.isPresent() && optUser.get().getCliente() != null) {
                            c = optUser.get().getCliente();
                        } else {
                            c = clienteRepository.findByEmail(username);
                        }
                        if (c != null) res.setCliente(c);
                        else {
                            String nombre = username;
                            int at = username.indexOf('@');
                            if (at > 0) nombre = username.substring(0, at).replace('.', ' ');
                            reserva.cl.eva2.model.Cliente nuevo = new reserva.cl.eva2.model.Cliente(nombre, username, "");
                                clienteRepository.save(nuevo);
                                var optU = appUserRepository.findByUsername(username);
                                if (optU.isPresent()) {
                                    var u = optU.get();
                                    u.setCliente(nuevo);
                                    appUserRepository.save(u);
                                }
                                res.setCliente(nuevo);
                        }
                    }
                }
            }
        }
    if (reservaForm.getMesaId() != null) mesaRepository.findById(java.util.Optional.ofNullable(reservaForm.getMesaId()).orElse(null)).ifPresent(res::setMesa);
        if (StringUtils.hasText(reservaForm.getFechaHoraStr())) {
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
            res.setFechaHora(LocalDateTime.parse(reservaForm.getFechaHoraStr(), fmt));
        }
        res.setNumeroPersonas(reservaForm.getNumeroPersonas());
        // Verificar capacidad de la mesa
        if (res.getMesa() != null) {
            Integer capacidad = res.getMesa().getCapacidad();
            if (res.getNumeroPersonas() != null && capacidad != null && res.getNumeroPersonas() > capacidad) {
                bindingResult.rejectValue("numeroPersonas", "capacity", "El número de personas excede la capacidad de la mesa");
                model.addAttribute("clientes", clienteRepository.findAll());
                model.addAttribute("mesas", mesaRepository.findAll());
                return "editarReserva";
            }
        }

        // Verificar conflicto de reservas y dar información del conflicto (si existe)
        java.util.Optional<Reserva> conflictoEdit = reservaService.encontrarConflicto(res);
        if (conflictoEdit.isPresent()) {
            Reserva c = conflictoEdit.get();
            String who = c.getCliente() != null ? c.getCliente().getNombre() : "otro cliente";
            String when = c.getFechaHora() != null ? c.getFechaHora().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) : "(hora desconocida)";
            bindingResult.rejectValue("mesaId", "conflict", "La mesa ya está reservada en ese horario por " + who + " (" + when + ")");
            model.addAttribute("clientes", clienteRepository.findAll());
            model.addAttribute("mesas", mesaRepository.findAll());
            return "editarReserva";
        }
        reservaService.guardar(res);
        redirectAttributes.addFlashAttribute("success", "Reserva actualizada");
        return "redirect:/reservas";
    }

    @PostMapping("/reservas/{id}/cancelar")
    public String cancelarReserva(@PathVariable Long id) {
        reservaService.cancelar(id);
        return "redirect:/reservas";
    }

    @PostMapping("/reservas/{id}/eliminar")
    public String eliminarReserva(@PathVariable Long id, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        boolean ok = reservaService.eliminar(id);
        if (ok) {
            redirectAttributes.addFlashAttribute("success", "Reserva eliminada");
        } else {
            redirectAttributes.addFlashAttribute("error", "Sólo se pueden eliminar reservas que estén canceladas");
        }
        return "redirect:/reservas";
    }

    @PostMapping("/reservas/{id}/confirmar")
    public String confirmarReservaLlegada(@PathVariable Long id, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        reservaService.ocupar(id);
        redirectAttributes.addFlashAttribute("success", "Reserva marcada como ocupada");
        return "redirect:/reservas";
    }

    @PostMapping("/reservas/{id}/liberar")
    public String liberarMesa(@PathVariable Long id, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        reservaService.liberar(id);
        redirectAttributes.addFlashAttribute("success", "Mesa liberada (reserva finalizada)");
        return "redirect:/reservas";
    }

    @GetMapping("/mesas/{mesaId}/reservas")
    public String verReservasMesa(@PathVariable Long mesaId,
                                  @RequestParam(name = "fecha", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                                  Model model) {
        reserva.cl.eva2.model.Mesa mesa = mesaRepository.findById(mesaId).orElse(null);
        if (mesa == null) {
            model.addAttribute("error", "Mesa no encontrada");
            model.addAttribute("reservas", java.util.Collections.emptyList());
            return "mesaReservas";
        }
        java.time.LocalDateTime inicio;
        java.time.LocalDateTime fin;
        if (fecha != null) {
            inicio = fecha.atStartOfDay();
            fin = fecha.atTime(LocalTime.MAX);
        } else {
            // por defecto mostrar reservas de hoy
            LocalDate hoy = LocalDate.now();
            inicio = hoy.atStartOfDay();
            fin = hoy.atTime(LocalTime.MAX);
        }
        model.addAttribute("mesa", mesa);
        model.addAttribute("fecha", fecha != null ? fecha.toString() : LocalDate.now().toString());
        model.addAttribute("reservas", reservaService.listarReservasPorMesaEntre(mesa, inicio, fin));
        return "mesaReservas";
    }

}
