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
