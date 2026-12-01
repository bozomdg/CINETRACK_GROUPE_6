package dao;

import connexion.DatabaseConnection;
import modele.Client;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClientDaoImpl implements ClientDaoInterface {
    @Override public List<Client> rechercher(String texte) throws SQLException {
        String sql="""
                SELECT id_client,nom_client,prenom,email,telephone FROM client
                WHERE strpos(lower(nom_client || ' ' || prenom),lower(?))>0
                   OR strpos(lower(prenom || ' ' || nom_client),lower(?))>0
                   OR strpos(lower(COALESCE(email,'')),lower(?))>0
                ORDER BY nom_client,prenom,id_client
                """;
        List<Client> clients=new ArrayList<>();
        try (Connection c=DatabaseConnection.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
            for (int i=1;i<=3;i++) ps.setString(i,texte);
            try (ResultSet r=ps.executeQuery()) {
                while(r.next()) clients.add(new Client(r.getInt(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5)));
            }
        }
        return clients;
    }

    @Override public boolean enregistrer(Client client) throws SQLException {
        String sql=client.id()==0 ? "INSERT INTO client(nom_client,prenom,email,telephone) VALUES(?,?,?,?)"
                : "UPDATE client SET nom_client=?,prenom=?,email=?,telephone=? WHERE id_client=?";
        try (Connection c=DatabaseConnection.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setString(1,client.nom()); ps.setString(2,client.prenom());
            ps.setString(3,client.email()); ps.setString(4,client.telephone());
            if (client.id()>0) ps.setInt(5,client.id());
            return ps.executeUpdate()==1;
        }
    }

    @Override public boolean supprimer(int id) throws SQLException {
        try (Connection c=DatabaseConnection.getConnection(); PreparedStatement ps=c.prepareStatement("DELETE FROM client WHERE id_client=?")) {
            ps.setInt(1,id);
            return ps.executeUpdate()==1;
        }
    }
}
