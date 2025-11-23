package reserva.cl.eva2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import reserva.cl.eva2.model.Cliente;

/**
 * Repositorio para la entidad `Cliente`.
 *
 * Proporciona operaciones CRUD y una búsqueda por email que se usa
 * frecuentemente para enlazar `AppUser` con su `Cliente` correspondiente.
 */
public interface ClienteRepository extends JpaRepository<Cliente, Long> {
	Cliente findByEmail(String email);
}
