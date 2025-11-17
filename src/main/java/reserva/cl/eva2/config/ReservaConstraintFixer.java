package reserva.cl.eva2.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Ensure the DB check constraint for reserva.estado includes the OCUPADA value.
 * This runs at startup and is safe (uses IF EXISTS when dropping the constraint).
 */
@Component
public class ReservaConstraintFixer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(ReservaConstraintFixer.class);

    private final JdbcTemplate jdbc;

    public ReservaConstraintFixer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        try {
            log.info("Ensuring reserva.estado check constraint allows OCUPADA (if database constraint exists it'll be replaced)");
            // Drop existing constraint if present, then add with the three allowed states
            // This uses SQL that works on Postgres and H2 (H2 supports DROP CONSTRAINT IF EXISTS and ADD CONSTRAINT CHECK)
            jdbc.execute("ALTER TABLE reserva DROP CONSTRAINT IF EXISTS reserva_estado_check");
            jdbc.execute("ALTER TABLE reserva ADD CONSTRAINT reserva_estado_check CHECK (estado IN ('CONFIRMADA','OCUPADA','FINALIZADA','CANCELADA'))");
            log.info("reserva.estado check constraint ensured");
        } catch (Exception ex) {
            // Don't break startup if DB doesn't allow altering (log and continue)
            log.warn("No se pudo asegurar la constraint reserva_estado_check: {}", ex.getMessage());
        }
    }
}
