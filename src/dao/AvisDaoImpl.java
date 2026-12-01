package dao;

import connexion.DatabaseConnection;
import java.sql.*;

public class AvisDaoImpl implements AvisDaoInterface {
    @Override public boolean enregistrer(int reservation,int note,String commentaire) throws SQLException {
        String sql="""
                INSERT INTO avis_film(id_reservation,note,commentaire)
                SELECT r.id_reservation,?,?
                FROM reservation r JOIN seance s USING(id_seance) JOIN film f USING(id_film)
                WHERE r.id_reservation=? AND r.statut='CONFIRMEE' AND NOT s.is_deleted
                  AND ((s.date_seance+s.heure_debut+f.duree*INTERVAL '1 minute') AT TIME ZONE 'Indian/Mauritius')
                      <= CURRENT_TIMESTAMP
                ON CONFLICT (id_reservation) DO NOTHING
                """;
        try (Connection c=DatabaseConnection.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setInt(1,note); ps.setString(2,commentaire); ps.setInt(3,reservation);
            return ps.executeUpdate()==1;
        }
    }
}
