package dao;

import connexion.DatabaseConnection;
import modele.Statistiques;
import modele.Statistiques.LigneFilm;
import modele.Statistiques.LigneSeance;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class StatistiqueDaoImpl implements StatistiqueDaoInterface {
    private static final String PERIODE = """
            WITH bornes AS (SELECT ?::date debut, ?::date fin),
            seances_periode AS (
                SELECT s.* FROM seance s CROSS JOIN bornes b
                WHERE NOT s.is_deleted
                  AND (b.debut IS NULL OR s.date_seance >= b.debut)
                  AND (b.fin IS NULL OR s.date_seance <= b.fin)
            ),
            ventes AS (
                SELECT r.* FROM reservation r JOIN seances_periode s USING (id_seance)
                WHERE r.statut='CONFIRMEE'
            )
            """;

    @Override public Statistiques charger(LocalDate debut,LocalDate fin) throws SQLException {
        try (Connection c=DatabaseConnection.getConnection()) {
            c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            c.setReadOnly(true);
            c.setAutoCommit(false);
            int nbFilms,nbSalles,nbSeances,nbReservations,nbBillets;
            double recette;
            try (PreparedStatement ps=requete(c,debut,fin,"""
                    SELECT (SELECT COUNT(*) FROM film WHERE NOT is_deleted),
                           (SELECT COUNT(*) FROM salle WHERE NOT is_deleted),
                           (SELECT COUNT(*) FROM seances_periode),
                           COUNT(*),COALESCE(SUM(nb_place),0),COALESCE(SUM(nb_place*prix_unitaire),0)
                    FROM ventes
                    """); ResultSet rs=ps.executeQuery()) {
                rs.next(); nbFilms=rs.getInt(1); nbSalles=rs.getInt(2); nbSeances=rs.getInt(3);
                nbReservations=rs.getInt(4); nbBillets=rs.getInt(5); recette=rs.getDouble(6);
            }
            List<LigneFilm> films=new ArrayList<>();
            try (PreparedStatement ps=requete(c,debut,fin,"""
                    SELECT f.titre,SUM(v.nb_place) AS billets,SUM(v.nb_place*v.prix_unitaire) AS recette
                    FROM ventes v JOIN seances_periode s USING (id_seance) JOIN film f USING (id_film)
                    GROUP BY f.id_film,f.titre ORDER BY billets DESC,f.titre
                    """); ResultSet rs=ps.executeQuery()) {
                while (rs.next()) films.add(new LigneFilm(rs.getString(1),rs.getInt(2),rs.getDouble(3)));
            }
            List<LigneSeance> seances=new ArrayList<>();
            try (PreparedStatement ps=requete(c,debut,fin,"""
                    SELECT s.id_seance,f.titre,a.nom_salle,s.date_seance,s.heure_debut,a.capacite_salle,
                        COALESCE((SELECT SUM(v.nb_place) FROM ventes v WHERE v.id_seance=s.id_seance),0)
                    FROM seances_periode s JOIN film f USING (id_film) JOIN salle a USING (id_salle)
                    ORDER BY s.date_seance,s.heure_debut,s.id_seance
                    """); ResultSet rs=ps.executeQuery()) {
                while (rs.next()) seances.add(new LigneSeance(rs.getInt(1),rs.getString(2),rs.getString(3),
                        rs.getString(4)+" "+rs.getString(5),rs.getInt(6),rs.getInt(7)));
            }
            c.rollback();
            return new Statistiques(nbFilms,nbSalles,nbSeances,nbReservations,nbBillets,recette,films,seances);
        }
    }

    private PreparedStatement requete(Connection c,LocalDate debut,LocalDate fin,String sql) throws SQLException {
        PreparedStatement ps=c.prepareStatement(PERIODE+sql);
        ps.setObject(1,debut,Types.DATE);
        ps.setObject(2,fin,Types.DATE);
        return ps;
    }
}
