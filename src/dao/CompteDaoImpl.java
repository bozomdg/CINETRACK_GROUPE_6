package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import connexion.DatabaseConnection;
import modele.Compte;

public class CompteDaoImpl implements CompteDaoInterface {

    private static final int SEUIL_BLOCAGE = 3;

    @Override
    public Compte findByUsernameAndPassword(String identifiant, String password) throws SQLException {
        boolean email = identifiant.contains("@");
        String colonne = email ? "email" : "split_part(email,'@',1)";
        String sql = "SELECT id_user,email,role::text,bloque,tentatives_echouees,"
                + " CASE WHEN NOT bloque THEN mot_de_passe = crypt(?,mot_de_passe) ELSE FALSE END AS valide"
                + " FROM utilisateur WHERE NOT is_deleted AND lower(" + colonne + ")=lower(?)"
                + " ORDER BY id_user LIMIT 2 FOR UPDATE";
        try (Connection c=DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps=c.prepareStatement(sql)) {
                ps.setString(1,password); ps.setString(2,identifiant);
                int id,tentatives;
                String nom,role;
                boolean valide;
                try (ResultSet r=ps.executeQuery()) {
                    if (!r.next() || r.getBoolean("bloque")) { c.rollback(); return null; }
                    id=r.getInt("id_user"); nom=r.getString("email"); role=r.getString("role");
                    tentatives=r.getInt("tentatives_echouees");
                    valide=r.getBoolean("valide");
                    if (r.next()) { c.rollback(); return null; } // e-mail complet en cas d'homonymie
                }
                int nombre=valide ? 0 : tentatives+1;
                boolean bloque=nombre>=SEUIL_BLOCAGE;
                try (PreparedStatement maj=c.prepareStatement(
                        "UPDATE utilisateur SET tentatives_echouees=?,bloque=? WHERE id_user=?")) {
                    maj.setInt(1,nombre); maj.setBoolean(2,bloque); maj.setInt(3,id); maj.executeUpdate();
                }
                LogGestionnaireDaoImpl.ajouter(c,id,valide ? "Connexion réussie"
                        : bloque ? "Compte bloqué après échecs de connexion" : "Connexion refusée");
                c.commit();
                if (!valide) return null;
                String roleApp=switch(role) {
                    case "ADMINISTRATEUR" -> "admin";
                    case "MANAGER" -> "manager";
                    default -> "caissier";
                };
                return new Compte(id,nom,"",roleApp);
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    @Override public boolean debloquer(int id,int administrateur) throws SQLException {
        try (Connection c=DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps=c.prepareStatement("""
                    UPDATE utilisateur SET bloque=false,tentatives_echouees=0
                    WHERE id_user=? AND NOT is_deleted AND bloque
                    """)) {
                ps.setInt(1,id);
                boolean modifie=ps.executeUpdate()==1;
                if (modifie) LogGestionnaireDaoImpl.ajouter(c,administrateur,"Déblocage du compte #" + id);
                c.commit();
                return modifie;
            } catch (SQLException e) { c.rollback(); throw e; }
        }
    }

    // recuperer tous les comptes du personnel (CAISSIER et MANAGER dans la base)
    @Override
    public List<Compte> findAllGestionnaires() {
        List<Compte> liste = new ArrayList<>();
        String sql = "SELECT id_user, email, role::text, bloque FROM utilisateur "
                + "WHERE role IN ('CAISSIER', 'MANAGER') AND is_deleted = FALSE ORDER BY id_user";

        try {
            Connection con = DatabaseConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(sql);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                int id = rs.getInt("id_user");
                String email = rs.getString("email");
                String role = rs.getString("role");
                String roleAffiche = "MANAGER".equalsIgnoreCase(role) ? "manager" : "caissier";
                Compte c = new Compte(id, email, "", roleAffiche);
                c.setBloque(rs.getBoolean("bloque"));
                liste.add(c);
            }

            rs.close();
            ps.close();
            con.close();

        } catch (SQLException e) {
            System.out.println("Erreur findAllGestionnaires : " + e.getMessage());
        }

        return liste;
    }

    // ajouter un gestionnaire a partir d'un objet Compte
    @Override
    public boolean insertGestionnaire(Compte c) {
        return insertGestionnaire(c.getUsername(), c.getPassword(), c.getRole());
    }

    // ajouter avec rôle par défaut (CAISSIER)
    @Override
    public boolean insertGestionnaire(String email, String password) {
        return insertGestionnaire(email, password, "CAISSIER");
    }

    // ajouter avec rôle spécifié (CAISSIER ou MANAGER)
    @Override
    public boolean insertGestionnaire(String email, String password, String role) {
        
        String emailFinal;
        if (email.contains("@")) {
            emailFinal = email.trim();
        } else {
            emailFinal = email.trim().toLowerCase() + "@cinetrack.com";
        }

        String roleDb = "MANAGER".equalsIgnoreCase(role) ? "MANAGER" : "CAISSIER";

        String sql = "INSERT INTO utilisateur (email, mot_de_passe, role) "
                + "VALUES (?, crypt(?, gen_salt('bf')), ?::role_user)";

        boolean ok = false;

        try {
            Connection con = DatabaseConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(sql);

            ps.setString(1, emailFinal);
            ps.setString(2, password);
            ps.setString(3, roleDb);

            int lignes = ps.executeUpdate();
            if (lignes > 0) {
                ok = true;
            }

            ps.close();
            con.close();

        } catch (SQLException e) {
            System.err.println("Création de compte impossible (SQLSTATE " + e.getSQLState() + ").");
        }

        return ok;
    }

    // supprimer un personnel avec son id (sauf admin)
    @Override
    public boolean deleteGestionnaire(int id) {
        String sql = "UPDATE utilisateur SET is_deleted = TRUE WHERE id_user = ? AND role != 'ADMINISTRATEUR'";
        boolean ok = false;

        try {
            Connection con = DatabaseConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(sql);

            ps.setInt(1, id);

            int lignes = ps.executeUpdate();
            if (lignes > 0) {
                ok = true;
            }

            ps.close();
            con.close();

        } catch (SQLException e) {
            System.out.println("Erreur deleteGestionnaire : " + e.getMessage());
        }

        return ok;
    }
}