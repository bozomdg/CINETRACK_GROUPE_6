package dao;

import java.sql.SQLException;
import java.util.List;
import modele.Client;

public interface ClientDaoInterface {
    List<Client> rechercher(String texte) throws SQLException;
    boolean enregistrer(Client client) throws SQLException;
    boolean supprimer(int id) throws SQLException;
}
