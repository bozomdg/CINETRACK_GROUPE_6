package service;

import dao.AvisDaoImpl;
import dao.AvisDaoInterface;
import exception.ValidationException;
import modele.Compte;
import java.sql.SQLException;

public class AvisService {
    private final AvisDaoInterface dao=new AvisDaoImpl();

    public void ajouter(Compte acteur,int reservation,int note,String commentaire) throws ValidationException {
        if (acteur==null || (!acteur.estAdministrateur() && !"caissier".equalsIgnoreCase(acteur.getRole())))
            throw new ValidationException("Saisie d'avis non autorisée.");
        commentaire=commentaire==null ? "" : commentaire.strip();
        if (reservation<=0 || note<1 || note>5 || commentaire.isEmpty() || commentaire.length()>500)
            throw new ValidationException("Un avis nécessite une note de 1 à 5 et un commentaire (500 caractères maximum).");
        try {
            if (!dao.enregistrer(reservation,note,commentaire))
                throw new ValidationException("Séance non terminée, réservation non confirmée ou avis déjà saisi.");
        } catch (SQLException e) { throw new ValidationException("Impossible d'enregistrer l'avis."); }
    }
}
