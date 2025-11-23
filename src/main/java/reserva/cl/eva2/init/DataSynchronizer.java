package reserva.cl.eva2.init;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import reserva.cl.eva2.repository.AppUserRepository;
import reserva.cl.eva2.repository.ClienteRepository;
import reserva.cl.eva2.repository.ReservaRepository;
import reserva.cl.eva2.model.Cliente;
import reserva.cl.eva2.model.AppUser;
import reserva.cl.eva2.model.Reserva;

import java.util.*;
import java.util.stream.Collectors;

@Component
@Order(100)
public class DataSynchronizer implements ApplicationRunner {

    /**
     * Clase encargada de sincronizar datos al iniciar la aplicación.
     *
     * Realiza acciones de mantenimiento como unir registros de `Cliente`
     * duplicados por email, enlazar `AppUser` con `Cliente` cuando coincidan
     * los emails y reasignar reservas si es necesario. Se ejecuta con orden
     * 100 para que corra después de inicializadores más prioritarios.
     */

    private final ClienteRepository clienteRepository;
    private final AppUserRepository appUserRepository;
    private final ReservaRepository reservaRepository;

    public DataSynchronizer(ClienteRepository clienteRepository,
                            AppUserRepository appUserRepository,
                            ReservaRepository reservaRepository) {
        this.clienteRepository = clienteRepository;
        this.appUserRepository = appUserRepository;
        this.reservaRepository = reservaRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
    // 1) Unificar Clientes por email (insensible a mayúsculas): elegir el id más pequeño como canónico
        List<Cliente> clientes = clienteRepository.findAll();
        Map<String, List<Cliente>> byEmail = clientes.stream()
                .filter(c -> c.getEmail() != null && !c.getEmail().isBlank())
                .collect(Collectors.groupingBy(c -> c.getEmail().toLowerCase()));

        for (Map.Entry<String, List<Cliente>> e : byEmail.entrySet()) {
            List<Cliente> list = e.getValue();
            if (list.size() <= 1) continue;
            list.sort(Comparator.comparingLong(Cliente::getId));
            Cliente canonical = list.get(0);
            List<Cliente> duplicates = list.subList(1, list.size());
            for (Cliente dup : duplicates) {
                // reasignar reservas
                List<Reserva> reservas = reservaRepository.findByCliente(dup);
                for (Reserva r : reservas) {
                    r.setCliente(canonical);
                }
                reservaRepository.saveAll(reservas);

                // reasignar AppUser que apuntan al duplicado
                List<AppUser> users = appUserRepository.findAll().stream()
                        .filter(u -> u.getCliente() != null && u.getCliente().getId().equals(dup.getId()))
                        .collect(Collectors.toList());
                for (AppUser u : users) {
                    u.setCliente(canonical);
                }
                appUserRepository.saveAll(users);

                // eliminar el cliente duplicado
                clienteRepository.delete(dup);
            }
        }

    // 2) Enlazar AppUser -> Cliente cuando sea posible (username == cliente.email)
        List<AppUser> users = appUserRepository.findAll();
        for (AppUser u : users) {
            if (u.getCliente() != null) continue;
            String username = u.getUsername();
            if (username == null || username.isBlank()) continue;
            Cliente c = clienteRepository.findByEmail(username);
            if (c != null) {
                u.setCliente(c);
                appUserRepository.save(u);
            }
        }

    // 3) Asignar reservas sin cliente intentando hallar un cliente cuyo email coincida con algún AppUser
        List<Reserva> reservasWithoutCliente = reservaRepository.findAll().stream()
                .filter(r -> r.getCliente() == null)
                .collect(Collectors.toList());
        for (Reserva r : reservasWithoutCliente) {
            // Intentos de inferir AppUser -> Cliente mediante heurísticas no son seguros aquí.
            // Por eso se omite salvo que podamos encontrar un cliente comparando otros campos.
        }

        // Log summary to console
        System.out.println("DataSynchronizer: clientes unified by email and AppUser->Cliente links updated.");
        System.out.println("Total clientes: " + clienteRepository.count() + ", total appusers: " + appUserRepository.count());
    }
}
