package reserva.cl.eva2.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reserva.cl.eva2.model.Mesa;
import reserva.cl.eva2.model.Reserva;
import reserva.cl.eva2.repository.MesaRepository;
import reserva.cl.eva2.repository.ReservaRepository;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
/**
 * Servicio que encapsula la lógica de negocio relacionada con reservas y
 * mesas. Este servicio ofrece métodos para buscar reservas, comprobar
 * conflictos de horario, cambiar el estado de reservas y consultar mesas
 * disponibles según una fecha y número de personas.
 *
 * Se anota con `@Transactional` para que las operaciones de lectura/escritura
 * sobre repositorios se ejecuten dentro de una transacción coherente.
 */
public class ReservaService {

    private final ReservaRepository reservaRepository;
    private final MesaRepository mesaRepository;

    public ReservaService(ReservaRepository reservaRepository, MesaRepository mesaRepository) {
        this.reservaRepository = reservaRepository;
        this.mesaRepository = mesaRepository;
    }

    public List<Reserva> listarTodas() {
        return reservaRepository.findAll();
    }

    public Optional<Reserva> findById(Long id) {
        return reservaRepository.findById(id);
    }

    public List<Reserva> findByCliente(reserva.cl.eva2.model.Cliente cliente) {
        return reservaRepository.findByCliente(cliente);
    }

    public List<Reserva> findByClienteEmail(String email) {
        return reservaRepository.findByClienteEmail(email);
    }

    public List<Mesa> listarMesas() {
        return mesaRepository.findAll();
    }

    /** Devuelve las reservas de una mesa entre dos instantes (incluye los límites). */
    public List<Reserva> listarReservasPorMesaEntre(Mesa mesa, java.time.LocalDateTime inicio, java.time.LocalDateTime fin) {
        return reservaRepository.findByMesaAndFechaHoraBetween(mesa, inicio, fin);
    }

    public Reserva guardar(Reserva r) {
        return reservaRepository.save(r);
    }

    /**
     * Comprueba si existe conflicto de reservas para la misma mesa en un intervalo.
     * Excluye la reserva con el mismo id (cuando se actualiza).
     * Asume duración de 2 horas por reserva (consistente con mesasDisponibles).
     */
    public boolean hayConflicto(Reserva r) {
        if (r.getMesa() == null || r.getFechaHora() == null) return false;
        Duration dur = Duration.ofHours(2);
        LocalDateTime inicio = r.getFechaHora().minus(dur);
        LocalDateTime fin = r.getFechaHora().plus(dur);
        List<Reserva> ocupadas = reservaRepository.findByMesaAndFechaHoraBetween(r.getMesa(), inicio, fin);
        for (Reserva o : ocupadas) {
            // tratar CONFIRMADA y OCUPADA como reservas que ocupan la mesa
            if (!(o.getEstado() == Reserva.Estado.CONFIRMADA || o.getEstado() == Reserva.Estado.OCUPADA)) continue;
            if (r.getId() != null && r.getId().equals(o.getId())) continue; // misma reserva al actualizar
            return true;
        }
        return false;
    }

    /**
     * Devuelve una reserva que conflija con la proporcionada (misma mesa y solapamiento),
     * o empty si no hay conflicto. Trata CONFIRMADA/OCUPADA como ocupando la mesa.
     */
    public java.util.Optional<Reserva> encontrarConflicto(Reserva r) {
        if (r.getMesa() == null || r.getFechaHora() == null) return java.util.Optional.empty();
        Duration dur = Duration.ofHours(2);
        LocalDateTime inicio = r.getFechaHora().minus(dur);
        LocalDateTime fin = r.getFechaHora().plus(dur);
        List<Reserva> ocupadas = reservaRepository.findByMesaAndFechaHoraBetween(r.getMesa(), inicio, fin);
        for (Reserva o : ocupadas) {
            if (!(o.getEstado() == Reserva.Estado.CONFIRMADA || o.getEstado() == Reserva.Estado.OCUPADA)) continue;
            if (r.getId() != null && r.getId().equals(o.getId())) continue;
            return java.util.Optional.of(o);
        }
        return java.util.Optional.empty();
    }

    public void cancelar(Long id) {
        reservaRepository.findById(id).ifPresent(res -> {
            res.setEstado(Reserva.Estado.CANCELADA);
            reservaRepository.save(res);
        });
    }

    /**
     * Marca la reserva como ocupada (check-in del cliente)
     */
    public void ocupar(Long id) {
        reservaRepository.findById(id).ifPresent(res -> {
            res.setEstado(Reserva.Estado.OCUPADA);
            reservaRepository.save(res);
        });
    }

    /**
     * Marca la reserva como finalizada (cliente se retiró) y libera la mesa.
     */
    public void liberar(Long id) {
        reservaRepository.findById(id).ifPresent(res -> {
            res.setEstado(Reserva.Estado.FINALIZADA);
            reservaRepository.save(res);
        });
    }

    /**
     * Elimina una reserva sólo si está en estado CANCELADA. Devuelve true si se eliminó.
     */
    public boolean eliminar(Long id) {
        return reservaRepository.findById(id).map(res -> {
            if (res.getEstado() == Reserva.Estado.CANCELADA) {
                reservaRepository.delete(res);
                return true;
            }
            return false;
        }).orElse(false);
    }

    /**
     * Busca mesas disponibles en un intervalo (asume duración fija de 2 horas por reserva)
     */
    public List<Mesa> mesasDisponibles(LocalDateTime fechaHora, int numeroPersonas) {
        List<Mesa> resultado = new ArrayList<>();
        // duración de reserva 2 horas
        Duration dur = Duration.ofHours(2);
        LocalDateTime inicio = fechaHora.minus(dur);
        LocalDateTime fin = fechaHora.plus(dur);

        for (Mesa m : mesaRepository.findAll()) {
            if (m.getCapacidad() < numeroPersonas) continue;
            List<Reserva> ocupadas = reservaRepository.findByMesaAndFechaHoraBetween(m, inicio, fin);
            // Considerar reservas CONFIRMADA u OCUPADA como ocupando la mesa
            boolean libre = ocupadas.stream().noneMatch(res -> res.getEstado() == Reserva.Estado.CONFIRMADA || res.getEstado() == Reserva.Estado.OCUPADA);
            if (libre) resultado.add(m);
        }
        return resultado;
    }

}
