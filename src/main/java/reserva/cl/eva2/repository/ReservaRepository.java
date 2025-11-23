package reserva.cl.eva2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import reserva.cl.eva2.model.Mesa;
import reserva.cl.eva2.model.Reserva;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {
    /**
     * Busca reservas de una mesa en el intervalo [inicio, fin].
     */
    List<Reserva> findByMesaAndFechaHoraBetween(Mesa mesa, LocalDateTime inicio, LocalDateTime fin);

    /**
     * Devuelve reservas por su estado (p. ej. CONFIRMADA, OCUPADA).
     */
    List<Reserva> findByEstado(Reserva.Estado estado);

    /**
     * Busca reservas asociadas a un objeto Cliente.
     */
    List<Reserva> findByCliente(reserva.cl.eva2.model.Cliente cliente);

    /**
     * Busca reservas por email del cliente. Útil cuando el registro de
     * Cliente no está vinculado directamente al AppUser y sólo se conoce el email.
     */
    List<Reserva> findByClienteEmail(String email);

    /**
     * Devuelve todas las reservas de una mesa concreta.
     */
    List<Reserva> findByMesa(reserva.cl.eva2.model.Mesa mesa);
}
