package reserva.cl.eva2.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import reserva.cl.eva2.repository.AppUserRepository;
import reserva.cl.eva2.model.AppUser;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /**
     * Configuración de seguridad de la aplicación.
     *
     * Define el `PasswordEncoder` (BCrypt), el `UserDetailsService` que
     * carga usuarios desde la base de datos y la cadena de filtros de seguridad
     * para proteger rutas y recursos estáticos. Las rutas de administración
     * se restringen al rol `ADMIN`.
     */

    private final AppUserRepository userRepository;

    public SecurityConfig(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return username -> userRepository.findByUsername(username)
                .map(this::toUserDetails)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }

    private UserDetails toUserDetails(AppUser u) {
        return User.withUsername(u.getUsername())
                .password(u.getPassword())
                .roles(u.getRole().replace("ROLE_", ""))
                .build();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
        .authorizeHttpRequests(auth -> auth
            // Permitir sólo recursos estáticos y endpoints de autenticación
            .requestMatchers("/css/**", "/js/**", "/images/**", "/register", "/login").permitAll()
            // Endpoints de administración
            .requestMatchers("/admin/**").hasRole("ADMIN")
            .requestMatchers("/reservas/*/confirmar", "/reservas/*/liberar", "/reservas/*/eliminar").hasRole("ADMIN")
            // El resto de endpoints de la aplicación requieren autenticación
            .anyRequest().authenticated()
        )
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/reservas", true)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/")
                )
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
                .headers(headers -> headers.frameOptions().sameOrigin());

        return http.build();
    }
}
