package dao;
import java.sql.SQLException;
import java.time.LocalDate;
import modele.Statistiques;

public interface StatistiqueDaoInterface {
    Statistiques charger(LocalDate debut, LocalDate fin) throws SQLException;
}
