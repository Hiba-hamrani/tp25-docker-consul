package ma.emsi.voitureservice;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
public class VoitureServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(VoitureServiceApplication.class, args);
    }

    // @LoadBalanced : "http://service-client" est résolu par Consul (pas d'adresse fixe)
    @Bean
    @LoadBalanced
    RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Bean
    CommandLineRunner initVoitures(VoitureRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.save(new Voiture(null, "Toyota", "Yaris", "12345-A-1", 1L));
                repository.save(new Voiture(null, "Dacia", "Logan", "6789-B-26", 2L));
                repository.save(new Voiture(null, "Peugeot", "208", "4321-H-40", 3L));
            }
        };
    }
}
