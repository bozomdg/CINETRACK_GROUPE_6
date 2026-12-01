package service;

import dao.ClientDaoImpl;
import dao.ClientDaoInterface;
import exception.ValidationException;
import modele.Client;
import modele.Compte;
import java.sql.SQLException;
import java.util.List;

public class ClientService {
    private final ClientDaoInterface dao;
    public ClientService() { this(new ClientDaoImpl()); }
    public ClientService(ClientDaoInterface dao) { this.dao=dao; }

    public List<Client> rechercher(Compte acteur,String texte) throws ValidationException {
        verifierAcces(acteur);
        try { return dao.rechercher(nettoyer(texte)); }
        catch(SQLException e) { throw new ValidationException("Impossible de charger les dossiers clients."); }
    }

    public void enregistrer(Compte acteur,int id,String nom,String prenom,String email,String telephone) throws ValidationException {
        verifierAcces(acteur);
        nom=nettoyer(nom); prenom=nettoyer(prenom); email=nettoyer(email); telephone=nettoyer(telephone);
        if (id<0 || nom.isEmpty() || prenom.isEmpty() || nom.length()>80 || prenom.length()>80)
            throw new ValidationException("Nom et prénom obligatoires (80 caractères maximum).");
        if (!email.isEmpty() && (email.length()>120 || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")))
            throw new ValidationException("Adresse e-mail invalide.");
        if (!telephone.isEmpty() && !telephone.matches("[+0-9(). -]{5,20}"))
            throw new ValidationException("Numéro de téléphone invalide.");
        try {
            if (!dao.enregistrer(new Client(id,nom,prenom,videVersNull(email),videVersNull(telephone))))
                throw new ValidationException("Client introuvable.");
        } catch(SQLException e) {
            throw new ValidationException("23505".equals(e.getSQLState())
                    ? "Cette adresse e-mail est déjà utilisée." : "Impossible d'enregistrer ce client.");
        }
    }

    public void supprimer(Compte acteur,int id) throws ValidationException {
        if (acteur==null || !"admin".equalsIgnoreCase(acteur.getRole()))
            throw new ValidationException("Seul l'administrateur peut supprimer une fiche client.");
        if (id<=0) throw new ValidationException("Sélectionnez un client.");
        try {
            if (!dao.supprimer(id)) throw new ValidationException("Client introuvable.");
        } catch(SQLException e) {
            throw new ValidationException("23503".equals(e.getSQLState())
                    ? "Ce client a un historique de réservations." : "Impossible de supprimer ce client.");
        }
    }

    private void verifierAcces(Compte acteur) throws ValidationException {
        if (acteur==null || (!"admin".equalsIgnoreCase(acteur.getRole()) && !"caissier".equalsIgnoreCase(acteur.getRole())))
            throw new ValidationException("Accès au fichier clients non autorisé.");
    }
    private String nettoyer(String texte) { return texte==null ? "" : texte.strip(); }
    private String videVersNull(String texte) { return texte.isEmpty() ? null : texte; }
}
