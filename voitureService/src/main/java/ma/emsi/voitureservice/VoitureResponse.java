package ma.emsi.voitureservice;

public record VoitureResponse(Long id, String marque, String modele, String matricule, Client client) {
}
