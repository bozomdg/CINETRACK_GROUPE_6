package dao;

import java.util.List;
import modele.Seance;
import exception.ValidationException;

/**
 * Interface DAO définissant le contrat d'accès aux données pour les Séances.
 */
public interface SeanceDaoInterface {

    List<Seance> findAll();

    List<Seance> findByFilm(int idFilm);

    List<Seance> findByDate(String date);

    boolean insert(Seance s) throws ValidationException;

    boolean update(Seance s) throws ValidationException;

    boolean delete(int id);
}
