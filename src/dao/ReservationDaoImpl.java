package dao;

import connexion.DatabaseConnection;
import modele.Reservation;
import modele.Tarif;

import java.sql.*;
import java.util.*;

public class ReservationDaoImpl implements ReservationDaoInterface {
    @Override public List<Reservation> findBySeance(int idSeance) { return lire(idSeance); }
    @Override public List<Reservation> findAll() { return lire(null); }

    private List<Reservation> lire(Integer idSeance) {
        String sql = """
                SELECT r.id_reservation,r.id_seance,c.nom_client,c.prenom,r.nb_place,r.id_client,
                       r.statut,r.prix_unitaire,t.categorie,
                       (SELECT string_agg(p.numero_place, ', ' ORDER BY p.numero_place)
                         FROM place_reservee p WHERE p.id_reservation=r.id_reservation) AS places,
                       (SELECT string_agg('CT-' || b.id_billet, ', ' ORDER BY b.rang)
                         FROM billet b WHERE b.id_reservation=r.id_reservation) AS billets
                FROM reservation r JOIN client c USING(id_client) JOIN tarif t USING(id_tarif)
                """ + (idSeance == null ? "" : " WHERE r.id_seance=? ") + " ORDER BY r.id_reservation DESC";
        List<Reservation> reservations = new ArrayList<>();
        try (Connection c=DatabaseConnection.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
            if (idSeance != null) ps.setInt(1,idSeance);
            try (ResultSet rs=ps.executeQuery()) {
                while (rs.next()) {
                    Reservation r=new Reservation(rs.getInt("id_reservation"),rs.getInt("id_seance"),
                            rs.getString("nom_client"),rs.getString("prenom"),rs.getInt("nb_place"),
                            null,rs.getInt("id_client"),"client");
                    r.setStatut(rs.getString("statut"));
                    r.setCategorieTarif(rs.getString("categorie"));
                    r.setPrixUnitaire(rs.getBigDecimal("prix_unitaire"));
                    r.setNumerosPlaces(rs.getString("places"));
                    r.setBillets(rs.getString("billets"));
                    reservations.add(r);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de lire les réservations. Vérifiez la migration SQL.",e);
        }
        return reservations;
    }

    @Override public List<Tarif> findTarifs() throws SQLException {
        List<Tarif> tarifs = new ArrayList<>();
        try (Connection c=DatabaseConnection.getConnection();
             PreparedStatement ps=c.prepareStatement("SELECT categorie,prix FROM tarif ORDER BY categorie");
             ResultSet rs=ps.executeQuery()) {
            while (rs.next()) tarifs.add(new Tarif(rs.getString(1),rs.getBigDecimal(2)));
        }
        return tarifs;
    }

    @Override public Set<String> findPlacesOccupees(int idSeance) {
        Set<String> places=new HashSet<>();
        try (Connection c=DatabaseConnection.getConnection();
             PreparedStatement ps=c.prepareStatement("SELECT numero_place FROM place_reservee WHERE id_seance=?")) {
            ps.setInt(1,idSeance);
            try (ResultSet rs=ps.executeQuery()) {
                while (rs.next()) places.add(rs.getString(1));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de lire les places réservées.",e);
        }
        return places;
    }

    @Override public boolean insert(Reservation r) throws SQLException { return insertAvecPlaces(r,List.of()); }

    @Override public boolean insertAvecPlaces(Reservation r,List<String> numeros) throws SQLException {
        try (Connection c=DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                int tarif=idTarif(c,r.getCategorieTarif());
                int client=r.getIdClient()!=null ? r.getIdClient() : idClient(c,r.getNomClient(),r.getPrenomClient());
                int id;
                // Le trigger retire les places et crée exactement un billet par place.
                try (PreparedStatement ps=c.prepareStatement("""
                     INSERT INTO reservation(nb_place,statut,id_client,id_seance,id_tarif)
                       VALUES(?,'CONFIRMEE',?,?,?) RETURNING id_reservation
                     """)) {
                    ps.setInt(1,r.getNbPlaces()); ps.setInt(2,client);
                    ps.setInt(3,r.getIdSeance()); ps.setInt(4,tarif);
                    try (ResultSet rs=ps.executeQuery()) { rs.next(); id=rs.getInt(1); }
                }
                if (!numeros.isEmpty()) {
                    try (PreparedStatement ps=c.prepareStatement("""
                            INSERT INTO place_reservee(numero_place,id_seance,id_reservation) VALUES(?,?,?)
                            """)) {
                        for (String numero : numeros) {
                            ps.setString(1,numero); ps.setInt(2,r.getIdSeance()); ps.setInt(3,id); ps.addBatch();
                        }
                        ps.executeBatch();
                    }
                }
                c.commit();
                r.setIdReservation(id);
                return true;
            } catch (SQLException e) {
                c.rollback();
                if ("23505".equals(e.getSQLState()))
                    throw new SQLException("Une des places choisies est déjà réservée.",e);
                if ("P0001".equals(e.getSQLState()))
                    throw new SQLException("Séance indisponible ou nombre de places insuffisant.",e);
                if (e.getSQLState() == null) throw e; // messages métier créés ci-dessous
                throw new SQLException("Impossible d'enregistrer la réservation.",e);
            }
        }
    }

    private int idTarif(Connection c,String categorie) throws SQLException {
        try (PreparedStatement ps=c.prepareStatement("SELECT id_tarif FROM tarif WHERE categorie::text=?")) {
            ps.setString(1,categorie);
            try (ResultSet r=ps.executeQuery()) { if (r.next()) return r.getInt(1); }
        }
        throw new SQLException("Tarif introuvable. Rafraîchissez la liste.");
    }

    private int idClient(Connection c,String nom,String prenom) throws SQLException {
        try (PreparedStatement ps=c.prepareStatement("SELECT id_client FROM client WHERE nom_client=? AND prenom=? ORDER BY id_client LIMIT 2")) {
            ps.setString(1,nom); ps.setString(2,prenom);
            try (ResultSet r=ps.executeQuery()) {
                if (r.next()) {
                    int id=r.getInt(1);
                    if (r.next()) throw new SQLException("Plusieurs clients portent ce nom. Sélectionnez une fiche client.");
                    return id;
                }
            }
        }
        try (PreparedStatement ps=c.prepareStatement("INSERT INTO client(nom_client,prenom) VALUES(?,?) RETURNING id_client")) {
            ps.setString(1,nom); ps.setString(2,prenom);
            try (ResultSet r=ps.executeQuery()) { r.next(); return r.getInt(1); }
        }
    }

    @Override public boolean annuler(int idReservation,Integer acteur) throws SQLException {
        try (Connection c=DatabaseConnection.getConnection();
             PreparedStatement ps=c.prepareStatement("CALL ct_annuler_reservation(?,?)")) {
            ps.setInt(1,idReservation);
            if (acteur==null) ps.setNull(2,Types.INTEGER); else ps.setInt(2,acteur);
            ps.execute();
            return true;
        } catch (SQLException e) {
            if ("P0001".equals(e.getSQLState())) return false;
            throw e;
        }
    }
}
