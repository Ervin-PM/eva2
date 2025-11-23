package reserva.cl.eva2.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
/**
 * Representa una reserva de mesa en el restaurante.
 *
 * Contiene información sobre el cliente que hizo la reserva, la mesa reservada,
 * la fecha y hora previstas y el número de personas. También mantiene el
 * estado actual de la reserva (confirmada, ocupada, finalizada o cancelada).
 */
public class Reserva {

    /**
     * Estados posibles de una reserva:
     * - CONFIRMADA: reserva válida y pendiente de llegada del cliente.
     * - OCUPADA: el cliente llegó y la mesa está en uso.
     * - FINALIZADA: la reserva ya se cumplió y la mesa quedó libre.
     * - CANCELADA: la reserva fue cancelada y no se debe considerar activa.
     */
    public enum Estado {CONFIRMADA, OCUPADA, FINALIZADA, CANCELADA}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Cliente cliente;

    @ManyToOne(optional = false)
    private Mesa mesa;

    @NotNull(message = "La fecha y hora es obligatoria")
    private LocalDateTime fechaHora;

    @NotNull(message = "El número de personas es obligatorio")
    @Min(value = 1, message = "El número de personas debe ser al menos 1")
    private Integer numeroPersonas;

    @Enumerated(EnumType.STRING)
    private Estado estado = Estado.CONFIRMADA;

    // Constructores, getters y setters: métodos simples para manipular la entidad.

    public Reserva() {
    }

    public Reserva(Cliente cliente, Mesa mesa, LocalDateTime fechaHora, Integer numeroPersonas) {
        this.cliente = cliente;
        this.mesa = mesa;
        this.fechaHora = fechaHora;
        this.numeroPersonas = numeroPersonas;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public Mesa getMesa() {
        return mesa;
    }

    public void setMesa(Mesa mesa) {
        this.mesa = mesa;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
    }

    public Integer getNumeroPersonas() {
        return numeroPersonas;
    }

    public void setNumeroPersonas(Integer numeroPersonas) {
        this.numeroPersonas = numeroPersonas;
    }

    public Estado getEstado() {
        return estado;
    }

    public void setEstado(Estado estado) {
        this.estado = estado;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Reserva reserva = (Reserva) o;
        return Objects.equals(id, reserva.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
