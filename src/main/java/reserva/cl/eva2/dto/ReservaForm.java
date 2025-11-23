package reserva.cl.eva2.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ReservaForm {

    /**
     * DTO usado para el binding del formulario de creación/edición de reservas.
     *
     * - `fechaHoraStr` guarda la fecha en formato HTML5 `datetime-local`:
     *   "yyyy-MM-dd'T'HH:mm". Se validan longitud y no nulidad desde las
     *   anotaciones de `jakarta.validation`.
     */

    /**
     * DTO usado por los formularios de creación/edición de reservas.
     *
     * - `fechaHoraStr` utiliza el formato `yyyy-MM-dd'T'HH:mm` para
     *   enlazar con el input `datetime-local` en las plantillas.
     */

    private Long id;

    @NotNull(message = "Seleccione un cliente")
    private Long clienteId;

    @NotNull(message = "Seleccione una mesa")
    private Long mesaId;

    @NotNull(message = "La fecha y hora es obligatoria")
    @Size(min = 16, message = "Formato de fecha inválido")
    private String fechaHoraStr; // yyyy-MM-dd'T'HH:mm

    @NotNull(message = "El número de personas es obligatorio")
    @Min(value = 1, message = "El número de personas debe ser al menos 1")
    private Integer numeroPersonas;

    public ReservaForm() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

    public Long getMesaId() {
        return mesaId;
    }

    public void setMesaId(Long mesaId) {
        this.mesaId = mesaId;
    }

    public String getFechaHoraStr() {
        return fechaHoraStr;
    }

    public void setFechaHoraStr(String fechaHoraStr) {
        this.fechaHoraStr = fechaHoraStr;
    }

    public Integer getNumeroPersonas() {
        return numeroPersonas;
    }

    public void setNumeroPersonas(Integer numeroPersonas) {
        this.numeroPersonas = numeroPersonas;
    }
}
