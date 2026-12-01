package service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;

import dao.ReservationDaoImpl;
import dao.ReservationDaoInterface;
import dao.SeanceDaoImpl;
import dao.SalleDaoImpl;
import dao.SalleDaoInterface;
import dao.SeanceDaoInterface;
import exception.SalleErreur;
import exception.ValidationException;
import modele.Compte;
import modele.Reservation;
import modele.Salle;
import modele.Seance;
import modele.Tarif;

/**
 * Service pour les séances et les réservations.
 * Vérifie les données avant de les envoyer aux DAO.
 */
public class SeanceService {

    private SeanceDaoInterface seanceDAO;
    private ReservationDaoInterface reservationDAO;
    private SalleDaoInterface salleDAO;

    public SeanceService() {
        this.seanceDAO = new SeanceDaoImpl();
        this.reservationDAO = new ReservationDaoImpl();
        this.salleDAO = new SalleDaoImpl();
    }

    /** Retourne toutes les séances */
    public List<Seance> getAllSeances() {
        return seanceDAO.findAll();
    }

    /** Retourne les séances d'une date  */
    public List<Seance> getSeancesParDate(String date) throws ValidationException {
        if (estVide(date)) throw new ValidationException("La date de recherche ne peut pas être vide.");
        return rechercherSeances(date, null, null);
    }

    public List<Seance> rechercherSeances(String date, Integer salle, Integer film) throws ValidationException {
        String jour = null;
        if (!estVide(date)) {
            try { jour = LocalDate.parse(date.trim()).toString(); }
            catch (DateTimeParseException e) { throw new ValidationException("Date invalide : utilisez AAAA-MM-JJ."); }
        }
        List<Seance> liste = jour == null ? seanceDAO.findAll() : seanceDAO.findByDate(jour);
        return liste.stream().filter(s -> salle == null || s.getIdSalle() == salle)
                .filter(s -> film == null || s.getIdFilm() == film).toList();
    }

    /** Ajoute une séance */
    public boolean ajouterSeance(String idFilmStr, String idSalleStr, String date, String heure, String placesStr)
            throws ValidationException, SalleErreur {

        Seance s = construireSeance(0, idFilmStr, idSalleStr, date, heure, placesStr);

        if (!seanceDAO.insert(s)) {
            throw new ValidationException("Impossible d'ajouter la séance.");
        }
        return true;
    }

    /** Modifie une séance */
    public boolean modifierSeance(int idSeance, String idFilmStr, String idSalleStr, String date, String heure, String placesStr)
            throws ValidationException, SalleErreur {

        if (idSeance <= 0) {
            throw new ValidationException("Identifiant de séance invalide.");
        }

        Seance s = construireSeance(idSeance, idFilmStr, idSalleStr, date, heure, placesStr);

        if (!seanceDAO.update(s)) {
            throw new ValidationException("Échec de la modification de la séance.");
        }
        return true;
    }

    /** Supprime une séance */
    public boolean supprimerSeance(int idSeance) throws ValidationException {
        if (idSeance <= 0) {
            throw new ValidationException("Identifiant de séance invalide.");
        }
        if (!seanceDAO.delete(idSeance)) {
            throw new ValidationException("Séance introuvable ou réservations encore actives.");
        }
        return true;
    }

    public List<Tarif> getTarifs() throws SQLException {
        return reservationDAO.findTarifs();
    }

    /** Réserve des places pour un client (tarif par défaut NORMAL) */
    public boolean reserverPlaces(int idSeance, String nom, String prenom, String nbPlacesStr, Compte compteConnecte)
            throws ValidationException, SQLException {
        return reserverPlaces(idSeance, nom, prenom, nbPlacesStr, "NORMAL", compteConnecte);
    }

    /** Réserve des places pour un client avec catégorie tarifaire */
    public boolean reserverPlaces(int idSeance, String nom, String prenom, String nbPlacesStr, String categorieTarif, Compte compteConnecte)
            throws ValidationException, SQLException {
        return reserverPlaces(idSeance, nom, prenom, nbPlacesStr, categorieTarif, null, compteConnecte);
    }

    public boolean reserverPlaces(int idSeance, String nom, String prenom, String nbPlacesStr,
                                 String categorieTarif, Integer idClient, Compte compteConnecte)
            throws ValidationException, SQLException {

        if (idSeance <= 0) {
            throw new ValidationException("Séance invalide.");
        }
        if (estVide(nom) || estVide(prenom) || nom.strip().length() > 80 || prenom.strip().length() > 80) {
            throw new ValidationException("Nom et prénom du client obligatoires (80 caractères au maximum).");
        }
        if (estVide(nbPlacesStr)) {
            throw new ValidationException("Le nombre de places est obligatoire.");
        }
        if (compteConnecte == null || (!"admin".equalsIgnoreCase(compteConnecte.getRole()) && !"caissier".equalsIgnoreCase(compteConnecte.getRole()))) {
            throw new ValidationException("Utilisateur non identifié pour cette réservation.");
        }

        int nbPlaces;
        try {
            nbPlaces = Integer.parseInt(nbPlacesStr.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Le nombre de places doit être un nombre entier.");
        }

        if (nbPlaces <= 0) {
            throw new ValidationException("Le nombre de places doit être supérieur à 0.");
        }

        Reservation r = new Reservation(
                idSeance,
                nom.trim(),
                prenom.trim(),
                nbPlaces,
                compteConnecte.getId(),
                compteConnecte.getRole());
        r.setCategorieTarif(normaliserCategorie(categorieTarif));
        r.setIdClient(idClient);

        return reservationDAO.insert(r);
    }

    /** Retourne la capacité d'une salle (nombre de places du plan) */
    public int getCapaciteSalle(int idSalle) throws ValidationException {
        Salle salle = salleDAO.findById(idSalle);
        if (salle == null) {
            throw new ValidationException("Salle introuvable.");
        }
        return salle.getCapacite();
    }

    /** Retourne les numéros de places déjà réservées pour une séance */
    public Set<String> getPlacesOccupees(int idSeance) {
        return reservationDAO.findPlacesOccupees(idSeance);
    }

    /** Réserve des places précises choisies sur le plan de salle */
    public boolean reserverPlacesChoisies(int idSeance, String nom, String prenom,
                                          List<String> places, Compte compteConnecte) throws ValidationException, SQLException {
        return reserverPlacesChoisies(idSeance, nom, prenom, places, "NORMAL", null, compteConnecte);
    }

    /** Réserve des places précises choisies sur le plan, avec une catégorie tarifaire */
    public boolean reserverPlacesChoisies(int idSeance, String nom, String prenom,
                                          List<String> places, String categorieTarif, Integer idClient,
                                          Compte compteConnecte) throws ValidationException, SQLException {

        if (idSeance <= 0) {
            throw new ValidationException("Séance invalide.");
        }
        if (estVide(nom) || estVide(prenom) || nom.strip().length() > 80 || prenom.strip().length() > 80) {
            throw new ValidationException("Nom et prénom du client obligatoires (80 caractères au maximum).");
        }
        if (places == null || places.isEmpty()) {
            throw new ValidationException("Choisissez au moins une place sur le plan.");
        }
        if (compteConnecte == null || (!"admin".equalsIgnoreCase(compteConnecte.getRole()) && !"caissier".equalsIgnoreCase(compteConnecte.getRole()))) {
            throw new ValidationException("Utilisateur non identifié pour cette réservation.");
        }

        List<String> uniques = places.stream().distinct().toList();
        if (uniques.size() != places.size() || uniques.stream().anyMatch(p -> p == null || !p.matches("[A-Z]{1,7}(10|[1-9])")))
            throw new ValidationException("Les numéros de places doivent être valides et uniques.");
        Reservation r = new Reservation(
                idSeance,
                nom.trim(),
                prenom.trim(),
                places.size(),
                compteConnecte.getId(),
                compteConnecte.getRole());

        r.setCategorieTarif(normaliserCategorie(categorieTarif));
        r.setIdClient(idClient);

        return reservationDAO.insertAvecPlaces(r, places);
    }

    /** Retourne les réservations d'une séance */
    public List<Reservation> getReservationsParSeance(int idSeance) {
        return reservationDAO.findBySeance(idSeance);
    }

    /** Annule une réservation via la procédure PostgreSQL et laisse une trace. */
    public boolean annulerReservation(int idReservation, Compte acteur) throws ValidationException {
        if (acteur == null || (!acteur.estAdministrateur() && !"caissier".equalsIgnoreCase(acteur.getRole())))
            throw new ValidationException("Annulation non autorisée.");
        if (idReservation <= 0) throw new ValidationException("Identifiant de réservation invalide.");
        try {
            if (!reservationDAO.annuler(idReservation, acteur.getId()))
                throw new ValidationException("Réservation introuvable ou déjà annulée.");
            return true;
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible d'annuler la réservation.",e);
        }
    }

    private String normaliserCategorie(String categorie) throws ValidationException {
        if (estVide(categorie)) throw new ValidationException("Choisissez un tarif.");
        return categorie.trim().toUpperCase(java.util.Locale.ROOT);
    }

    public java.math.BigDecimal calculerTotal(Tarif tarif, int places) throws ValidationException {
        if (tarif == null || places <= 0) throw new ValidationException("Choisissez un tarif et un nombre de places positif.");
        return tarif.prix().multiply(java.math.BigDecimal.valueOf(places));
    }

    /** Retourne true si le texte est null ou vide */
    private boolean estVide(String texte) {
        return texte == null || texte.trim().isEmpty();
    }

    /** Vérifie les champs d'une séance et crée l'objet Seance */
    private Seance construireSeance(int idSeance, String idFilmStr, String idSalleStr,
                                    String date, String heure, String placesStr) throws ValidationException {

        // Tous les champs doivent être remplis
        if (estVide(idFilmStr) || estVide(idSalleStr) || estVide(date) || estVide(heure) || estVide(placesStr)) {
            throw new ValidationException("Tous les champs sont obligatoires.");
        }

        // Transformer les textes en nombres
        int idFilm;
        int idSalle;
        int places;
        try {
            idFilm = Integer.parseInt(idFilmStr.trim());
            idSalle = Integer.parseInt(idSalleStr.trim());
            places = Integer.parseInt(placesStr.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("ID Film, ID Salle et Places doivent être des nombres entiers.");
        }

        if (idFilm <= 0 || idSalle <= 0 || places < 0) {
            throw new ValidationException("Film et salle valides requis ; le nombre de places ne peut pas être négatif.");
        }
        String heureTrim;
        try {
            date = LocalDate.parse(date.trim()).toString();
            heureTrim = LocalTime.parse(heure.trim()).toString();
        } catch (DateTimeParseException e) {
            throw new ValidationException("Vérifiez la date (AAAA-MM-JJ) et l'heure (HH:MM).");
        }

        // idSeance > 0 : modification (la séance a déjà un id), sinon : ajout
        if (idSeance > 0) {
            return new Seance(idSeance, idFilm, idSalle, date.trim(), heureTrim, places);
        } else {
            return new Seance(idFilm, idSalle, date.trim(), heureTrim, places);
        }
    }
}