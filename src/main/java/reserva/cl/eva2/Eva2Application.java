package reserva.cl.eva2;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import reserva.cl.eva2.model.Cliente;
import reserva.cl.eva2.model.Mesa;
import reserva.cl.eva2.repository.ClienteRepository;
import reserva.cl.eva2.repository.MesaRepository;

@SpringBootApplication
public class Eva2Application {

	public static void main(String[] args) {
		SpringApplication.run(Eva2Application.class, args);
	}

	@Bean
	CommandLineRunner initData(MesaRepository mesaRepository, ClienteRepository clienteRepository) {
		return args -> {
			if (mesaRepository.count() == 0) {
				mesaRepository.save(new Mesa(1, 2, "Ventana"));
				mesaRepository.save(new Mesa(2, 4, "Centro"));
				mesaRepository.save(new Mesa(3, 6, "Privado"));
			}

			if (clienteRepository.count() == 0) {
				clienteRepository.save(new Cliente("Juan Perez", "juan@example.com", "+56912345678"));
			}
		};
	}

}
