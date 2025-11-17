package reserva.cl.eva2;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import reserva.cl.eva2.model.Cliente;
import reserva.cl.eva2.model.Mesa;
import reserva.cl.eva2.repository.ClienteRepository;
import reserva.cl.eva2.repository.MesaRepository;
import reserva.cl.eva2.repository.ReservaRepository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class ReservationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private MesaRepository mesaRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @BeforeEach
    public void setup() {
        reservaRepository.deleteAll();
        clienteRepository.deleteAll();
        mesaRepository.deleteAll();
    }

    @Test
    public void createAndListReservation() throws Exception {
        Cliente c = new Cliente();
        c.setNombre("Test User");
        c.setEmail("test@example.com");
        c.setTelefono("+56900000000");
        clienteRepository.save(c);

        Mesa m = new Mesa();
        m.setNumero(10);
        m.setCapacidad(4);
        m.setUbicacion("Test");
        mesaRepository.save(m);

        LocalDateTime fecha = LocalDateTime.now().plusDays(1).withHour(19).withMinute(0).withSecond(0).withNano(0);
        String fechaStr = fecha.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));

    mockMvc.perform(post("/reservas").with(user("test@example.com").roles("USER")).with(csrf())
        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
        .param("clienteId", String.valueOf(c.getId()))
        .param("mesaId", String.valueOf(m.getId()))
        .param("fechaHoraStr", fechaStr)
        .param("numeroPersonas", "2"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrlPattern("/reservas*"));

    mockMvc.perform(get("/reservas").with(user("test@example.com").roles("USER")))
        .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Test User")))
                .andExpect(content().string(Matchers.containsString("10")));
    }
}
