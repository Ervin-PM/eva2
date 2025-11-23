package reserva.cl.eva2.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import reserva.cl.eva2.model.AppUser;
import reserva.cl.eva2.repository.AppUserRepository;

@Component
public class AdminUserInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminUserInitializer.class);

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserInitializer(AppUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        String adminUsername = "admin@demo.local";
        if (userRepository.findByUsername(adminUsername).isEmpty()) {
            AppUser admin = new AppUser();
            admin.setUsername(adminUsername);
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setRole("ROLE_ADMIN");
            userRepository.save(admin);
            log.info("Admin user created: {} (password: admin123)", adminUsername);
        }
        // Crear un usuario de prueba para uso rápido en revisiones/manual testing
        String userUsername = "user@demo.local";
        if (userRepository.findByUsername(userUsername).isEmpty()) {
            AppUser user = new AppUser();
            user.setUsername(userUsername);
            user.setPassword(passwordEncoder.encode("user123"));
            user.setRole("ROLE_USER");
            userRepository.save(user);
            log.info("Test user created: {} (password: user123)", userUsername);
        }
    }
}
