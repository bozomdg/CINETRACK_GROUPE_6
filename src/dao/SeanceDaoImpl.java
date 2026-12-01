package dao;

import connexion.DatabaseConnection;
import exception.ValidationException;
import modele.Seance;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class SeanceDaoImpl implements SeanceDaoInterface {
    @Override public List<Seance> findAll() { return rechercher("", null); }
    @Override public List<Seance> findByFilm(int film) { return rechercher(" AND id_film = ?", film); }
    @Override public List<Seance> findByDate(String date) { return rechercher(" AND date_seance = ?", LocalDate.parse(date)); }

    private List<Seance> rechercher(String condition, Object filtre) {
        String sql = "SELECT * FROM seance WHERE NOT is_deleted" + condition
                + " ORDER BY date_seance, heure_debut, id_seance";
        List<Seance> resultats = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (filtre != null) ps.setObject(1, filtre);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    resultats.add(new Seance(r.getInt("id_seance"), r.getInt("id_film"), r.getInt("id_salle"),
                            r.getString("date_seance"), r.getString("heure_debut"), r.getInt("place_dispo")));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de charger les séances.", e);
        }
        return resultats;
    }

    @Override public boolean insert(Seance s) throws ValidationException { return enregistrer(s, false); }
    @Override public boolean update(Seance s) throws ValidationException { return enregistrer(s, true); }

    private boolean enregistrer(Seance s, boolean modification) throws ValidationException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                // Le contrôle et l'écriture restent indissociables, même pour deux postes.
                try (PreparedStatement verrou = c.prepareStatement("LOCK TABLE seance IN SHARE ROW EXCLUSIVE MODE")) {
                    verrou.execute();
                }
                int capacite = valeur(c, "SELECT capacite_salle FROM salle WHERE id_salle = ? AND NOT is_deleted",
                        s.getIdSalle(), "Salle introuvable.");
                int duree = valeur(c, "SELECT duree FROM film WHERE id_film = ? AND NOT is_deleted",
                        s.getIdFilm(), "Film introuvable.");
                if (s.getPlacesDispo() < 0 || s.getPlacesDispo() > capacite) {
                    throw new ValidationException("Cette salle a " + capacite + " places au maximum.");
                }
                if (modification) verifierReservations(c, s, capacite);
                LocalDate jour = LocalDate.parse(s.getDateSeance());
                LocalTime heure = LocalTime.parse(s.getHeure());
                LocalDateTime debut = jour.atTime(heure);
                String conflits = """
                        SELECT s.id_seance, s.date_seance, s.heure_debut
                        FROM seance s JOIN film f USING (id_film)
                        WHERE NOT s.is_deleted AND s.id_salle = ? AND s.id_seance <> ?
                          AND s.date_seance + s.heure_debut < ?
                          AND s.date_seance + s.heure_debut + f.duree * INTERVAL '1 minute' > ?
                        ORDER BY s.date_seance, s.heure_debut LIMIT 1
                        """;
                try (PreparedStatement ps = c.prepareStatement(conflits)) {
                    ps.setInt(1, s.getIdSalle()); ps.setInt(2, s.getIdSeance());
                    ps.setObject(3, debut.plusMinutes(duree)); ps.setObject(4, debut);
                    try (ResultSet r = ps.executeQuery()) {
                        if (r.next()) throw new ValidationException("Conflit avec la séance #" + r.getInt(1)
                                + " du " + r.getString(2) + " à " + r.getString(3) + " dans cette salle.");
                    }
                }
                String sql = modification
                        ? "UPDATE seance SET id_film=?, id_salle=?, date_seance=?, heure_debut=?, place_dispo=? WHERE id_seance=? AND NOT is_deleted"
                        : "INSERT INTO seance (id_film, id_salle, date_seance, heure_debut, place_dispo) VALUES (?,?,?,?,?)";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1,s.getIdFilm()); ps.setInt(2,s.getIdSalle()); ps.setObject(3,jour);
                    ps.setObject(4,heure); ps.setInt(5,s.getPlacesDispo());
                    if (modification) ps.setInt(6,s.getIdSeance());
                    boolean ok = ps.executeUpdate() == 1;
                    c.commit();
                    return ok;
                }
            } catch (SQLException | ValidationException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) throw new ValidationException("Un créneau existe déjà à cette heure.");
            throw new IllegalStateException("Impossible d'enregistrer la séance.", e);
        }
    }

    private static int valeur(Connection c, String sql, int id, String erreur)
            throws SQLException, ValidationException {
        try (PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setInt(1,id);
            try (ResultSet r=ps.executeQuery()) {
                if (!r.next()) throw new ValidationException(erreur);
                return r.getInt(1);
            }
        }
    }

    private static void verifierReservations(Connection c, Seance s, int capacite)
            throws SQLException, ValidationException {
        String sql = """
                SELECT s.id_film, s.id_salle, s.date_seance, s.heure_debut, s.place_dispo,
                       COALESCE((SELECT SUM(r.nb_place) FROM reservation r
                                 WHERE r.id_seance=s.id_seance AND r.statut <> 'ANNULEE'),0) AS reservees
                FROM seance s WHERE s.id_seance=? AND NOT s.is_deleted
                """;
        try (PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setInt(1,s.getIdSeance());
            try (ResultSet r=ps.executeQuery()) {
                if (!r.next()) throw new ValidationException("Séance introuvable.");
                int reservees=r.getInt("reservees");
                if (reservees == 0) return;
                boolean deplacee = r.getInt("id_film") != s.getIdFilm() || r.getInt("id_salle") != s.getIdSalle()
                        || !r.getObject("date_seance", LocalDate.class).equals(LocalDate.parse(s.getDateSeance()))
                        || !r.getObject("heure_debut", LocalTime.class).equals(LocalTime.parse(s.getHeure()));
                if (deplacee) throw new ValidationException("Annulez d'abord les réservations avant de déplacer cette séance.");
                if (s.getPlacesDispo() + reservees > capacite)
                    throw new ValidationException("Il reste au maximum " + (capacite-reservees) + " places compte tenu des réservations.");
            }
        }
    }

    @Override public boolean delete(int id) {
        String sql = """
                UPDATE seance s SET is_deleted=TRUE WHERE id_seance=? AND NOT is_deleted
                  AND NOT EXISTS (SELECT 1 FROM reservation r WHERE r.id_seance=s.id_seance AND r.statut <> 'ANNULEE')
                """;
        try (Connection c=DatabaseConnection.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setInt(1,id);
            return ps.executeUpdate()==1;
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de supprimer la séance.", e);
        }
    }
}
