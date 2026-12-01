package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import connexion.DatabaseConnection;
import exception.FilmIntrouvable;
import modele.Film;

/**
 * Implémentation JDBC PostgreSQL de FilmDaoInterface.
 */
public class FilmDaoImpl implements FilmDaoInterface {
    private static final String COLONNES = """
            SELECT f.id_film,f.titre,f.genre,f.duree,f.synopsis,
                   COALESCE((SELECT AVG(a.note) FROM avis_film a JOIN reservation r USING(id_reservation)
                             JOIN seance s USING(id_seance) WHERE s.id_film=f.id_film
                             AND r.statut='CONFIRMEE'),0) AS note_moyenne
            FROM film f
            """;

    @Override
    public List<Film> findAll() {
        List<Film> liste = new ArrayList<>();
        String sql = COLONNES + " WHERE NOT is_deleted ORDER BY id_film";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement st=con.prepareStatement(sql);
             ResultSet  rs  = st.executeQuery()) {

            while (rs.next()) {
                Film f = new Film(
                    rs.getInt("id_film"),
                    rs.getString("titre"),
                    rs.getString("genre"),
                    rs.getInt("duree"),
                    rs.getDouble("note_moyenne"),
                    rs.getString("synopsis")
                );
                liste.add(f);
            }

        } catch (SQLException e) {
            System.err.println("Erreur findAll film : " + e.getMessage());
        }

        return liste;
    }

    @Override
    public Film findById(int id) {
        String sql = COLONNES + " WHERE id_film=? AND NOT is_deleted";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);  
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return new Film(
                    rs.getInt("id_film"),
                    rs.getString("titre"),
                    rs.getString("genre"),
                    rs.getInt("duree"),
                    rs.getDouble("note_moyenne"),
                    rs.getString("synopsis")
                );
            } else {
                throw new FilmIntrouvable(id);
            }

        } catch (SQLException e) {
            System.err.println("Erreur findById film : " + e.getMessage());
            throw new FilmIntrouvable(id);
        }
    }

    @Override
    public List<Film> findByGenre(String genre) {
        List<Film> liste = new ArrayList<>();
        String sql = COLONNES + " WHERE lower(genre)=lower(?) AND NOT is_deleted ORDER BY id_film";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, genre);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                liste.add(new Film(
                    rs.getInt("id_film"),
                    rs.getString("titre"),
                    rs.getString("genre"),
                    rs.getInt("duree"),
                    rs.getDouble("note_moyenne"),
                    rs.getString("synopsis")
                ));
            }

        } catch (SQLException e) {
            System.err.println("Erreur findByGenre film : " + e.getMessage());
        }

        return liste;
    }

    @Override
    public boolean insert(Film f) {
        String sql = "INSERT INTO film (titre, genre, duree, synopsis) VALUES (?, ?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, f.getTitre());
            ps.setString(2, f.getGenre());
            ps.setInt   (3, f.getDuree());
            ps.setString(4, f.getSynopsis());

            int lignesAffectees = ps.executeUpdate();
            return lignesAffectees > 0;  

        } catch (SQLException e) {
            System.err.println("Erreur insert film : " + e.getMessage());
            return false;
        }
    }

    @Override
    public boolean update(Film f) {
        String sql = "UPDATE film SET titre=?, genre=?, duree=?, synopsis=? WHERE id_film=?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, f.getTitre());
            ps.setString(2, f.getGenre());
            ps.setInt   (3, f.getDuree());
            ps.setString(4, f.getSynopsis());
            ps.setInt   (5, f.getIdFilm());

            int lignes = ps.executeUpdate();
            if (lignes == 0) throw new FilmIntrouvable(f.getIdFilm());
            return true;

        } catch (SQLException e) {
            System.err.println("Erreur update film : " + e.getMessage());
            return false;
        }
    }

    @Override public boolean delete(int id,int acteur) {
        String sql="UPDATE film SET is_deleted=TRUE WHERE id_film=? AND NOT is_deleted";
        try (Connection c=DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps=c.prepareStatement(sql)) {
                ps.setInt(1,id);
                boolean ok=ps.executeUpdate()==1;
                if (ok) LogGestionnaireDaoImpl.ajouter(c,acteur,"Suppression Film #" + id);
                c.commit();
                return ok;
            } catch (SQLException e) { c.rollback(); throw e; }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de supprimer cet élément.",e);
        }
    }
}
