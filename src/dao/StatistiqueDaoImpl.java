package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import connexion.DatabaseConnection;
import modele.Statistiques;
import modele.Statistiques.LigneFilm;
import modele.Statistiques.LigneSeance;

/**
 * Requêtes de statistiques : uniquement des SELECT.
 */
public class StatistiqueDaoImpl implements StatistiqueDaoInterface {

    @Override
    public Statistiques charger() throws SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {

            // 1. Chiffres globaux
            String sqlGlobal =
                    "SELECT (SELECT COUNT(*) FROM film) AS nb_films, "
                            + "       (SELECT COUNT(*) FROM salle) AS nb_salles, "
                            + "       (SELECT COUNT(*) FROM seance) AS nb_seances, "
                            + "       (SELECT COUNT(*) FROM reservation WHERE statut = 'CONFIRMEE') AS nb_reservations, "
                            + "       (SELECT COALESCE(SUM(nb_place), 0) FROM reservation WHERE statut = 'CONFIRMEE') AS nb_billets, "
                            + "       (SELECT COALESCE(SUM(r.nb_place * t.prix), 0) FROM reservation r "
                            + "          JOIN tarif t ON t.id_tarif = r.id_tarif WHERE r.statut = 'CONFIRMEE') AS recette";

            int nbFilms = 0, nbSalles = 0, nbSeances = 0, nbReservations = 0, nbBillets = 0;
            double recette = 0;

            try (PreparedStatement ps = con.prepareStatement(sqlGlobal);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    nbFilms        = rs.getInt("nb_films");
                    nbSalles       = rs.getInt("nb_salles");
                    nbSeances      = rs.getInt("nb_seances");
                    nbReservations = rs.getInt("nb_reservations");
                    nbBillets      = rs.getInt("nb_billets");
                    recette        = rs.getDouble("recette");
                }
            }

            // 2. Recettes par film (les films sans réservation apparaissent à 0)
            String sqlFilms =
                    "SELECT f.titre, "
                            + "       COALESCE(SUM(r.nb_place) FILTER (WHERE r.statut = 'CONFIRMEE'), 0) AS billets, "
                            + "       COALESCE(SUM(r.nb_place * t.prix) FILTER (WHERE r.statut = 'CONFIRMEE'), 0) AS recette "
                            + "FROM film f "
                            + "LEFT JOIN seance s ON s.id_film = f.id_film "
                            + "LEFT JOIN reservation r ON r.id_seance = s.id_seance "
                            + "LEFT JOIN tarif t ON t.id_tarif = r.id_tarif "
                            + "GROUP BY f.id_film, f.titre "
                            + "ORDER BY recette DESC, f.titre";

            List<LigneFilm> parFilm = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(sqlFilms);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    parFilm.add(new LigneFilm(
                            rs.getString("titre"),
                            rs.getInt("billets"),
                            rs.getDouble("recette")));
                }
            }

            // 3. Remplissage des séances (capacité de la salle - places restantes)
            String sqlSeances =
                    "SELECT s.id_seance, f.titre, sa.nom_salle, s.date_seance, s.heure_debut, "
                            + "       sa.capacite_salle, s.place_dispo "
                            + "FROM seance s "
                            + "JOIN film f ON f.id_film = s.id_film "
                            + "JOIN salle sa ON sa.id_salle = s.id_salle "
                            + "ORDER BY s.date_seance, s.heure_debut";

            List<LigneSeance> parSeance = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(sqlSeances);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int capacite = rs.getInt("capacite_salle");
                    int vendues  = Math.max(0, capacite - rs.getInt("place_dispo"));
                    String heure = rs.getString("heure_debut");
                    if (heure != null && heure.length() >= 5) {
                        heure = heure.substring(0, 5);
                    }
                    parSeance.add(new LigneSeance(
                            rs.getInt("id_seance"),
                            rs.getString("titre"),
                            rs.getString("nom_salle"),
                            rs.getString("date_seance") + " " + heure,
                            capacite,
                            vendues));
                }
            }

            return new Statistiques(nbFilms, nbSalles, nbSeances, nbReservations,
                    nbBillets, recette, parFilm, parSeance);
        }
    }
}
