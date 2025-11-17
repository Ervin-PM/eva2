package reserva.cl.eva2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import reserva.cl.eva2.model.Mesa;
import reserva.cl.eva2.model.Reserva;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {
    List<Reserva> findByMesaAndFechaHoraBetween(Mesa mesa, LocalDateTime inicio, LocalDateTime fin);
    List<Reserva> findByEstado(Reserva.Estado estado);
    List<Reserva> findByCliente(reserva.cl.eva2.model.Cliente cliente);
    // buscar reservas por email del cliente (útil cuando las instancias de Cliente no coinciden)
    List<Reserva> findByClienteEmail(String email);
    List<Reserva> findByMesa(reserva.cl.eva2.model.Mesa mesa);
}
