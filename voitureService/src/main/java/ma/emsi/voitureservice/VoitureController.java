package ma.emsi.voitureservice;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/voiture")
public class VoitureController {

    // Nom du service dans Consul : aucune IP ni port en dur
    private static final String CLIENT_URL = "http://service-client/api/client/";

    private final VoitureRepository repository;
    private final RestTemplate restTemplate;

    public VoitureController(VoitureRepository repository, RestTemplate restTemplate) {
        this.repository = repository;
        this.restTemplate = restTemplate;
    }

    @GetMapping
    public List<VoitureResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    public VoitureResponse findById(@PathVariable Long id) {
        Voiture voiture = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Voiture introuvable"));
        return toResponse(voiture);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Voiture save(@RequestBody Voiture voiture) {
        return repository.save(voiture);
    }

    private VoitureResponse toResponse(Voiture v) {
        Client client = restTemplate.getForObject(CLIENT_URL + v.getClientId(), Client.class);
        return new VoitureResponse(v.getId(), v.getMarque(), v.getModele(), v.getMatricule(), client);
    }
}
