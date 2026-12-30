package ma.emsi.clientservice;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class ClientServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClientServiceApplication.class, args);
    }

    // Quelques clients de test, ajoutés seulement si la table est vide
    @Bean
    CommandLineRunner initClients(ClientRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.save(new Client(null, "Amal", 23f));
                repository.save(new Client(null, "Ali", 31f));
                repository.save(new Client(null, "Hiba", 22f));
            }
        };
    }
}
