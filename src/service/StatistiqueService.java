package service;

import java.sql.SQLException;

import dao.StatistiqueDaoImpl;
import dao.StatistiqueDaoInterface;
import exception.ValidationException;
import modele.Compte;
import modele.Statistiques;

/**
 * Service des statistiques : réservé au manager.
 */
public class StatistiqueService {

    private final StatistiqueDaoInterface dao = new StatistiqueDaoImpl();

    public Statistiques chargerStatistiques(Compte compte) throws ValidationException {
        if (compte == null || !"manager".equalsIgnoreCase(compte.getRole())) {
            throw new ValidationException("Accès refusé : les statistiques sont réservées au manager.");
        }
        try {
            return dao.charger();
        } catch (SQLException e) {
            throw new ValidationException("Erreur de chargement des statistiques : " + e.getMessage());
        }
    }
}
