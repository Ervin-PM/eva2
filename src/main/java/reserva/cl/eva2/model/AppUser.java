package reserva.cl.eva2.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import reserva.cl.eva2.model.Cliente;
import java.util.Objects;

@Entity
@Table(name = "app_user")
/**
 * Modelo que representa las credenciales y el rol de acceso de un usuario
 * de la aplicación. Está separado de `Cliente` para poder gestionar
 * autenticación/autorización sin mezclar información de perfil.
 *
 * - `username` almacena el email usado para login.
 * - `password` se guarda cifrada (BCrypt en la configuración estándar).
 * - `role` define el permiso (por ejemplo: ROLE_USER, ROLE_ADMIN).
 */
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    @NotBlank(message = "El usuario (email) es obligatorio")
    @Email(message = "El usuario debe ser un email válido")
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String role; // p.ej. ROLE_USER, ROLE_ADMIN

    @OneToOne
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    public AppUser() {
    }

    public AppUser(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AppUser appUser = (AppUser) o;
        return Objects.equals(id, appUser.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
