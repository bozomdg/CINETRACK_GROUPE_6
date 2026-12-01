package dao;

import java.sql.SQLException;

import modele.Statistiques;

/**
 * Accès en lecture seule aux statistiques (aucune écriture en base).
 */
public interface StatistiqueDaoInterface {

    Statistiques charger() throws SQLException;
}
