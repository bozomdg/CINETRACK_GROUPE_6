package modele;

import java.util.List;

/**
 * Résultat en lecture seule des statistiques affichées au manager.
 */
public record Statistiques(
        int nbFilms,
        int nbSalles,
        int nbSeances,
        int nbReservations,      // réservations confirmées
        int nbBillets,           // places vendues (réservations confirmées)
        double recetteTotale,    // en Rs
        List<LigneFilm> parFilm,
        List<LigneSeance> parSeance) {

    public record LigneSalle(String salle, int capacite, int vendues) {
        public double taux() { return capacite <= 0 ? 0 : (vendues * 100.0) / capacite; }
    }

    public List<LigneSalle> parSalle() {
        var totaux = new java.util.TreeMap<String,int[]>();
        for (var seance : parSeance) {
            int[] t = totaux.computeIfAbsent(seance.salle(), k -> new int[2]);
            t[0] += seance.capacite(); t[1] += seance.vendues();
        }
        return totaux.entrySet().stream()
                .map(e -> new LigneSalle(e.getKey(),e.getValue()[0],e.getValue()[1])).toList();
    }

    /** Recette d'un film (réservations confirmées uniquement). */
    public record LigneFilm(String titre, int billets, double recette) {}

    /** Remplissage d'une séance. */
    public record LigneSeance(int idSeance, String film, String salle, String dateHeure,
                              int capacite, int vendues) {
        public double taux() {
            return capacite <= 0 ? 0 : (vendues * 100.0) / capacite;
        }
    }
}
