package reserva.cl.eva2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import reserva.cl.eva2.model.AppUser;

import java.util.Optional;

/**
 * Repositorio para operaciones CRUD sobre `AppUser`.
 *
 * Incluye un método auxiliar para buscar usuarios por su `username` (email).
 */
public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUsername(String username);
}
