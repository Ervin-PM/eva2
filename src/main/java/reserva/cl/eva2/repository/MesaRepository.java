package reserva.cl.eva2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import reserva.cl.eva2.model.Mesa;

import java.util.Optional;

/**
 * Repositorio para la entidad `Mesa`.
 *
 * Incluye una búsqueda por número de mesa que puede ser útil para
 * operaciones administrativas y de importación de datos.
 */
public interface MesaRepository extends JpaRepository<Mesa, Long> {
    Optional<Mesa> findByNumero(Integer numero);
}
