package controlleur.fx;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import modele.Seance;
import modele.Tarif;
import modele.Client;
import modele.Reservation;
import service.ClientService;
import service.FilmService;
import service.SalleService;
import service.SeanceService;

import java.net.URL;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.ResourceBundle;

/**
 * Contrôleur JavaFX de la vue Séances (seances.fxml).
 * Gère l'affichage et la gestion des séances.
 */
public class SeanceFxController implements Initializable {

    // ───── Éléments FXML ──────────────────────────────────────────────────
    @FXML private TableView<Seance>                tableSeances;
    @FXML private TableColumn<Seance, Integer>     colIdSeance;
    @FXML private TableColumn<Seance, String>      colIdFilm;   // affiche le titre du film
    @FXML private TableColumn<Seance, String>      colIdSalle;
    @FXML private TableColumn<Seance, String>      colDate;
    @FXML private TableColumn<Seance, String>      colHeure;
    @FXML private TableColumn<Seance, Integer>     colPlaces;
    @FXML private TableColumn<Seance, String>      colStatut;

    @FXML private TextField   champFiltreDate;
    @FXML private ComboBox<OptionPlanning> filtreSalle;
    @FXML private ComboBox<OptionPlanning> filtreFilm;
    @FXML private TextField   champIdFilm;
    @FXML private TextField   champIdSalle;
    @FXML private TextField   champDate;
    @FXML private TextField   champHeure;
    @FXML private TextField   champPlaces;

    // Champs de réservation
    @FXML private TextField   champNomClient;
    @FXML private TextField   champPrenomClient;
    @FXML private TextField   champNbPlaces;
    @FXML private ComboBox<Tarif> comboTarif;
    @FXML private ComboBox<Client> clientExistant;
    @FXML private Label totalReservation, messageReservation;
    @FXML private Label       labelPlacesChoisies;

    // Zones de gestion des séances (masquées pour le caissier)
    @FXML private VBox        boxFormSeance;
    @FXML private VBox        boxBoutonsSeance;

    @FXML private Label       labelTitreFormulaire;
    @FXML private Label       labelMessage;

    // ───── Service & état ─────────────────────────────────────────────────
    private final SeanceService seanceService = new SeanceService();
    private final FilmService filmService = new FilmService();
    private final SalleService salleService = new SalleService();
    private final ClientService clientService = new ClientService();
    private final Map<Integer, String> nomsSalles = new HashMap<>();

    private record OptionPlanning(Integer id, String libelle) {
        @Override public String toString() { return libelle; }
    }
    /** id du film -> titre, pour afficher le nom du film dans le tableau */
    private final Map<Integer, String> titresFilms = new HashMap<>();
    private int idSeanceSelectionne = -1;
    private modele.Compte compteConnecte;

    /** Places choisies sur le plan, en attente du clic sur « Confirmer la réservation » */
    private final List<String> placesChoisies = new ArrayList<>();

    public void setCompteConnecte(modele.Compte compte) {
        this.compteConnecte = compte;

        // Le caissier ne peut que réserver : on masque ajout / modification / suppression
        boolean gestionAutorisee = peutGererSeances();
        boxFormSeance.setVisible(gestionAutorisee);
        boxFormSeance.setManaged(gestionAutorisee);
        boxBoutonsSeance.setVisible(gestionAutorisee);
        boxBoutonsSeance.setManaged(gestionAutorisee);
        chargerClients();
    }

    /** Le caissier n'a pas le droit d'ajouter, modifier ou supprimer une séance. */
    private boolean peutGererSeances() {
        return compteConnecte != null && "admin".equalsIgnoreCase(compteConnecte.getRole());
    }

    private boolean refuserSiCaissier() {
        if (!peutGererSeances()) {
            afficherMessage("Programmation réservée au rôle administrateur.", true);
            return true;
        }
        return false;
    }

    // ───── Initialisation ─────────────────────────────────────────────────
    @Override
    public void initialize(URL url, ResourceBundle rb) {

        // Configurer les colonnes avec PropertyValueFactory-style via lambda
        // (Seance n'a pas de SimpleProperty donc on utilise des lambdas)
        colIdSeance.setCellValueFactory(data ->
                new SimpleIntegerProperty(data.getValue().getIdSeance()).asObject());
        colIdFilm.setCellValueFactory(data -> {
            int idFilm = data.getValue().getIdFilm();
            return new SimpleStringProperty(titresFilms.getOrDefault(idFilm, "Film #" + idFilm));
        });
        colIdSalle.setCellValueFactory(data -> {
            int idSalle = data.getValue().getIdSalle();
            return new SimpleStringProperty(nomsSalles.getOrDefault(idSalle, "Salle #" + idSalle));
        });
        colDate.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getDateSeance()));
        colHeure.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().getHeure()));
        colPlaces.setCellValueFactory(data ->
                new SimpleIntegerProperty(data.getValue().getPlacesDispo()).asObject());
        colStatut.setCellValueFactory(data ->
                new SimpleStringProperty(
                        data.getValue().estComplete() ? "COMPLET" : "Disponible"
                ));

        // Colonne Statut colorée (rouge si complet, vert si dispo)
        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setStyle("COMPLET".equals(item)
                            ? "-fx-text-fill: #dc143c; -fx-font-weight: bold;"
                            : "-fx-text-fill: #28a745; -fx-font-weight: bold;");
                }
            }
        });

        comboTarif.setConverter(new StringConverter<>() {
            @Override
            public String toString(Tarif tarif) {
                if (tarif == null) return "";
                String libelle = switch (tarif.categorie()) {
                    case "NORMAL" -> "Normal";
                    case "ETUDIANT" -> "Étudiant";
                    case "ENFANT" -> "Enfant";
                    case "SENIOR" -> "Senior";
                    case "REDUIT" -> "Réduit";
                    case "ABONNEMENT" -> "Abonnement";
                    default -> tarif.categorie();
                };
                return libelle + " — " + tarif.prix().stripTrailingZeros().toPlainString() + " Rs";
            }

            @Override
            public Tarif fromString(String texte) {
                // Le menu ne permet pas de saisir un tarif libre.
                return null;
            }
        });
        clientExistant.valueProperty().addListener((observable, ancien, client) -> {
            boolean choisi = client != null;
            champNomClient.setEditable(!choisi);
            champPrenomClient.setEditable(!choisi);
            if (choisi) {
                champNomClient.setText(client.nom());
                champPrenomClient.setText(client.prenom());
            }
        });
        comboTarif.valueProperty().addListener((o, a, b) -> actualiserTotal());
        champNbPlaces.textProperty().addListener((o, a, b) -> actualiserTotal());
        tableSeances.getSelectionModel().selectedItemProperty().addListener(
                (observable, ancien, nouveau) -> selectionnerSeance(nouveau));
        chargerTarifs();
        chargerOptionsPlanning();
        chargerSeances();
    }

    // ───── Chargement ─────────────────────────────────────────────────────

    private void chargerClients() {
        if (compteConnecte == null) return;
        try { clientExistant.getItems().setAll(clientService.rechercher(compteConnecte, "")); }
        catch (exception.ValidationException e) { messageReservation.setText(e.getMessage()); }
    }

    @FXML private void saisirAutreClient() {
        clientExistant.getSelectionModel().clearSelection();
        champNomClient.clear();
        champPrenomClient.clear();
    }

    private void actualiserTotal() {
        try {
            var total = seanceService.calculerTotal(comboTarif.getValue(), Integer.parseInt(champNbPlaces.getText().trim()));
            totalReservation.setText("Total : " + total.stripTrailingZeros().toPlainString() + " Rs");
        } catch (exception.ValidationException | NumberFormatException e) {
            totalReservation.setText("Total : —");
        }
    }

    private void chargerOptionsPlanning() {
        titresFilms.clear();
        nomsSalles.clear();
        List<OptionPlanning> films = new ArrayList<>(List.of(new OptionPlanning(null, "Tous les films")));
        List<OptionPlanning> salles = new ArrayList<>(List.of(new OptionPlanning(null, "Toutes les salles")));
        for (var film : filmService.getAllFilms()) {
            titresFilms.put(film.getIdFilm(), film.getTitre());
            films.add(new OptionPlanning(film.getIdFilm(), film.getTitre()));
        }
        for (var salle : salleService.getAllSalles()) {
            nomsSalles.put(salle.getIdSalle(), salle.getNom());
            salles.add(new OptionPlanning(salle.getIdSalle(), salle.getNom()));
        }
        actualiserOptions(filtreFilm, films);
        actualiserOptions(filtreSalle, salles);
    }

    private void actualiserOptions(ComboBox<OptionPlanning> liste, List<OptionPlanning> options) {
        Integer id = liste.getValue() == null ? null : liste.getValue().id();
        liste.getItems().setAll(options);
        liste.setValue(options.stream().filter(o -> java.util.Objects.equals(o.id(), id))
                .findFirst().orElse(options.getFirst()));
    }

    private void chargerTarifs() {
        Tarif precedent = comboTarif.getValue();
        comboTarif.setValue(null);
        try {
            List<Tarif> tarifs = seanceService.getTarifs();
            comboTarif.getItems().setAll(tarifs);
            comboTarif.setPromptText(tarifs.isEmpty() ? "Aucun tarif configuré" : "Choisir un tarif");
            comboTarif.setDisable(tarifs.isEmpty());
            String categorie = precedent == null ? "NORMAL" : precedent.categorie();
            tarifs.stream().filter(t -> t.categorie().equals(categorie)).findFirst()
                    .ifPresent(comboTarif::setValue);
        } catch (SQLException e) {
            comboTarif.getItems().clear();
            comboTarif.setDisable(true);
            comboTarif.setPromptText("Tarifs indisponibles");
            System.err.println("Chargement des tarifs impossible (SQLSTATE " + e.getSQLState() + ").");
        }
    }

    private void chargerSeances() {
        try {
            List<Seance> seances = seanceService.rechercherSeances(champFiltreDate.getText(),
                    filtreSalle.getValue().id(), filtreFilm.getValue().id());
            viderFormulaire();
            tableSeances.setItems(FXCollections.observableArrayList(seances));
            afficherMessage("", false);
        } catch (Exception e) {
            afficherMessage("Erreur de chargement : " + e.getMessage(), true);
        }
    }

    // ───── Actions FXML ───────────────────────────────────────────────────

    @FXML
    private void handleRafraichir() {
        viderFormulaire();
        chargerTarifs();
        chargerClients();
        chargerOptionsPlanning();
        chargerSeances();
    }

    @FXML
    private void handleFiltrerDate() {
        chargerSeances();
    }

    private void selectionnerSeance(Seance s) {
        if (s == null) {
            idSeanceSelectionne = -1;
            viderPlacesChoisies();
            return;
        }

        if (s.getIdSeance() != idSeanceSelectionne) {
            viderPlacesChoisies();
        }
        idSeanceSelectionne = s.getIdSeance();
        champIdFilm.setText(String.valueOf(s.getIdFilm()));
        champIdSalle.setText(String.valueOf(s.getIdSalle()));
        champDate.setText(s.getDateSeance());
        champHeure.setText(s.getHeure());
        champPlaces.setText(String.valueOf(s.getPlacesDispo()));
        labelTitreFormulaire.setText("Modifier la séance");
        afficherMessage("Séance #" + s.getIdSeance() + " sélectionnée.", false);
    }

    @FXML
    private void handleAjouter() {
        if (refuserSiCaissier()) return;
        try {
            // SeanceService.ajouterSeance prend des String directement
            seanceService.ajouterSeance(
                    champIdFilm.getText().trim(),
                    champIdSalle.getText().trim(),
                    champDate.getText().trim(),
                    champHeure.getText().trim(),
                    champPlaces.getText().trim()
            );
            afficherMessage("✔ Séance ajoutée avec succès.", false);
            viderFormulaire();
            chargerSeances();
        } catch (Exception e) {
            afficherMessage("Erreur : " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleModifier() {
        if (refuserSiCaissier()) return;
        if (idSeanceSelectionne < 0) {
            afficherMessage("Sélectionnez une séance dans le tableau.", true);
            return;
        }
        try {
            // SeanceService.modifierSeance prend id + String
            seanceService.modifierSeance(
                    idSeanceSelectionne,
                    champIdFilm.getText().trim(),
                    champIdSalle.getText().trim(),
                    champDate.getText().trim(),
                    champHeure.getText().trim(),
                    champPlaces.getText().trim()
            );
            afficherMessage("✔ Séance modifiée avec succès.", false);
            viderFormulaire();
            chargerSeances();
        } catch (Exception e) {
            afficherMessage("Erreur : " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleSupprimer() {
        if (refuserSiCaissier()) return;
        if (idSeanceSelectionne < 0) {
            afficherMessage("Sélectionnez une séance dans le tableau.", true);
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Confirmer la suppression");
        confirmation.setHeaderText("Supprimer la séance #" + idSeanceSelectionne + " ?");
        confirmation.setContentText("Cette action est irréversible.");

        confirmation.showAndWait().ifPresent(reponse -> {
            if (reponse == ButtonType.OK) {
                try {
                    seanceService.supprimerSeance(idSeanceSelectionne);
                    afficherMessage("✔ Séance supprimée.", false);
                    viderFormulaire();
                    chargerSeances();
                } catch (Exception e) {
                    afficherMessage("Erreur : " + e.getMessage(), true);
                }
            }
        });
    }

    @FXML
    private void handleVider() {
        viderFormulaire();
    }

    // ───── Réservations ───────────────────────────────────────────────────

    @FXML
    private void handleReserver() {
        if (idSeanceSelectionne < 0) {
            messageReservation.setText("Sélectionnez d'abord une séance dans le tableau.");
            return;
        }

        String nom = champNomClient.getText().trim();
        String prenom = champPrenomClient.getText().trim();
        String nbPlaces = champNbPlaces.getText().trim();
        Tarif selection = comboTarif.getValue();
        if (selection == null) {
            messageReservation.setText(comboTarif.getItems().isEmpty()
                    ? "Aucun tarif disponible. Vérifiez la table tarif dans PostgreSQL puis rafraîchissez."
                    : "Choisissez un tarif pour la réservation.");
            return;
        }
        String tarif = selection.categorie();

        Client fiche = clientExistant.getValue();
        Integer idClient = fiche == null ? null : fiche.id();

        try {
            boolean succes;
            if (!placesChoisies.isEmpty()) {
                // Places choisies sur le plan : on les réserve maintenant, au clic sur Confirmer
                succes = seanceService.reserverPlacesChoisies(
                        idSeanceSelectionne, nom, prenom, placesChoisies, tarif, idClient, compteConnecte);
            } else {
                succes = seanceService.reserverPlaces(
                        idSeanceSelectionne, nom, prenom, nbPlaces, tarif, idClient, compteConnecte);
            }

            if (succes) {
                String detail = placesChoisies.isEmpty() ? "" : " (places " + String.join(", ", placesChoisies) + ")";
                messageReservation.setText("Réservation confirmée pour " + prenom + " " + nom
                        + detail + " — tarif " + tarif + ".");
                saisirAutreClient();
                chargerClients();
                champNbPlaces.clear();
                viderPlacesChoisies();
                comboTarif.setValue(comboTarif.getItems().stream()
                        .filter(t -> t.categorie().equals("NORMAL")).findFirst().orElse(null));
                chargerSeances(); // Met à jour le nombre de places restantes
            } else {
                messageReservation.setText("Échec de la réservation.");
            }
        } catch (Exception e) {
            messageReservation.setText(e.getMessage());
        }
    }

    /**
     * Ouvre le plan de la salle pour choisir les places.
     * Ne réserve RIEN : les places sont seulement mémorisées,
     * la réservation est faite par « Confirmer la réservation ».
     */
    @FXML
    private void handleChoisirPlaces() {
        Seance s = tableSeances.getSelectionModel().getSelectedItem();
        if (s == null) {
            afficherMessage("Sélectionnez d'abord une séance dans le tableau.", true);
            return;
        }

        try {
            int capacite = seanceService.getCapaciteSalle(s.getIdSalle());
            Set<String> occupees = seanceService.getPlacesOccupees(s.getIdSeance());

            String titre = "Séance #" + s.getIdSeance() + " — " + s.getDateSeance() + " à " + s.getHeure();
            List<String> choix = PlanSalleDialog.afficher(
                    tableSeances.getScene().getWindow(), titre, capacite, occupees);

            if (choix.isEmpty()) {
                return; // annulé : on garde l'éventuel choix précédent
            }

            placesChoisies.clear();
            placesChoisies.addAll(choix);
            idSeanceSelectionne = s.getIdSeance();

            // Le nombre de places suit le plan
            champNbPlaces.setText(String.valueOf(choix.size()));
            champNbPlaces.setDisable(true);
            labelPlacesChoisies.setText("Places choisies : " + String.join(", ", choix)
                    + "\n(cliquez sur « Confirmer la réservation » pour valider)");
            afficherMessage("Places sélectionnées, pas encore réservées.", false);
        } catch (Exception e) {
            afficherMessage("Erreur : " + e.getMessage(), true);
        }
    }

    /** Oublie les places choisies sur le plan */
    private void viderPlacesChoisies() {
        placesChoisies.clear();
        labelPlacesChoisies.setText("");
        champNbPlaces.setDisable(false);
    }

    @FXML
    private void handleVoirReservations() {
        if (idSeanceSelectionne < 0) {
            messageReservation.setText("Sélectionnez une séance pour voir ses réservations.");
            return;
        }
        try {
            List<Reservation> reservations = seanceService.getReservationsParSeance(idSeanceSelectionne);
            if (reservations.isEmpty()) {
                messageReservation.setText("Aucune réservation pour cette séance.");
                return;
            }
            record ActionReservation(ButtonType action, Reservation reservation) {}
            Dialog<ActionReservation> dialogue = new Dialog<>();
            dialogue.setTitle("Réservations — séance #" + idSeanceSelectionne);
            if (tableSeances.getScene() != null) dialogue.initOwner(tableSeances.getScene().getWindow());
            ButtonType annuler = new ButtonType("Annuler la réservation", ButtonBar.ButtonData.OK_DONE);
            ButtonType avis = new ButtonType("Enregistrer un avis", ButtonBar.ButtonData.OTHER);
            dialogue.getDialogPane().getButtonTypes().addAll(annuler, avis, ButtonType.CLOSE);
            ListView<Reservation> liste = new ListView<>(FXCollections.observableArrayList(reservations));
            liste.setPrefSize(590, 270);
            liste.setCellFactory(v -> new ListCell<>() {
                @Override protected void updateItem(Reservation r, boolean vide) {
                    super.updateItem(r, vide);
                    if (vide || r == null) { setText(null); return; }
                    setWrapText(true);
                    String billets = r.getBillets() == null ? "" : " | Billets : " + r.getBillets();
                    setText("#" + r.getIdReservation() + " · " + r.getPrenomClient() + " " + r.getNomClient()
                            + " · " + r.getStatut() + "\n" + r.getNbPlaces() + " place(s) · " + r.getCategorieTarif()
                            + " · " + r.getPrixUnitaire().multiply(java.math.BigDecimal.valueOf(r.getNbPlaces())) + " Rs"
                            + billets + (r.getNumerosPlaces() == null ? "" : " | Sièges : " + r.getNumerosPlaces()));
                }
            });
            var bouton = dialogue.getDialogPane().lookupButton(annuler);
            var boutonAvis = dialogue.getDialogPane().lookupButton(avis);
            bouton.setDisable(true);
            boutonAvis.setDisable(true);
            liste.getSelectionModel().selectedItemProperty().addListener((o, a, r) -> {
                bouton.setDisable(r == null || "ANNULEE".equals(r.getStatut()));
                boutonAvis.setDisable(r == null || !"CONFIRMEE".equals(r.getStatut()));
            });
            dialogue.getDialogPane().setContent(liste);
            dialogue.setResultConverter(b -> b == annuler || b == avis
                    ? new ActionReservation(b, liste.getSelectionModel().getSelectedItem()) : null);
            var choix = dialogue.showAndWait();
            if (choix.isEmpty()) return;
            Reservation reservation = choix.get().reservation();
            if (choix.get().action() == avis) {
                saisirAvis(reservation);
                return;
            }
            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                    "Annuler la réservation #" + reservation.getIdReservation() + " et rendre les places ?",
                    ButtonType.OK, ButtonType.CANCEL);
            if (confirmation.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                seanceService.annulerReservation(reservation.getIdReservation(), compteConnecte);
                chargerSeances();
                messageReservation.setText("Réservation annulée. Les places ont été libérées.");
            }
        } catch (Exception e) {
            messageReservation.setText(e.getMessage());
        }
    }

    private void saisirAvis(Reservation reservation) {
        Dialog<ButtonType> dialogue=new Dialog<>();
        dialogue.setTitle("Avis client — réservation #" + reservation.getIdReservation());
        if (tableSeances.getScene() != null) dialogue.initOwner(tableSeances.getScene().getWindow());
        Spinner<Integer> note=new Spinner<>(1,5,5);
        TextArea commentaire=new TextArea();
        commentaire.setPromptText("Commentaire communiqué par le client");
        commentaire.setWrapText(true);
        commentaire.setPrefRowCount(4);
        dialogue.getDialogPane().setContent(new VBox(8,new Label("Note sur 5"),note,commentaire));
        dialogue.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);
        if (dialogue.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK) return;
        try {
            new service.AvisService().ajouter(compteConnecte,reservation.getIdReservation(),note.getValue(),commentaire.getText());
            messageReservation.setText("Avis enregistré. La note moyenne est visible dans Films.");
        } catch (exception.ValidationException e) { messageReservation.setText(e.getMessage()); }
    }

    // ───── Utilitaires ────────────────────────────────────────────────────

    private void viderFormulaire() {
        idSeanceSelectionne = -1;
        champIdFilm.clear();
        champIdSalle.clear();
        champDate.clear();
        champHeure.clear();
        champPlaces.clear();
        labelTitreFormulaire.setText("Ajouter une séance");
        viderPlacesChoisies();
        tableSeances.getSelectionModel().clearSelection();
        afficherMessage("", false);
    }

    private void afficherMessage(String message, boolean estErreur) {
        labelMessage.setText(message);
        labelMessage.getStyleClass().removeAll("label-erreur", "label-succes");
        if (!message.isEmpty()) {
            labelMessage.getStyleClass().add(estErreur ? "label-erreur" : "label-succes");
        }
    }
}