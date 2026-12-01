package controlleur.fx;

import java.net.URL;
<<<<<<< HEAD
import java.util.List;
=======
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290
import java.util.ResourceBundle;
import java.util.Set;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
<<<<<<< HEAD
=======
import javafx.scene.layout.VBox;
>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290
import modele.Seance;
import service.CompteService;
import service.FilmService;
import service.SeanceService;

/**
 * Contrôleur JavaFX de la vue Séances (seances.fxml).
 * Gère l'affichage et la gestion des séances.
 */
public class SeanceFxController implements Initializable {

    // ───── Éléments FXML ──────────────────────────────────────────────────
    @FXML private TableView<Seance>                tableSeances;
    @FXML private TableColumn<Seance, Integer>     colIdSeance;
    @FXML private TableColumn<Seance, String>      colIdFilm;   // affiche le titre du film
    @FXML private TableColumn<Seance, Integer>     colIdSalle;
    @FXML private TableColumn<Seance, String>      colDate;
    @FXML private TableColumn<Seance, String>      colHeure;
    @FXML private TableColumn<Seance, Integer>     colPlaces;
    @FXML private TableColumn<Seance, String>      colStatut;

    @FXML private TextField   champFiltreDate;
    @FXML private TextField   champIdFilm;
    @FXML private TextField   champIdSalle;
    @FXML private TextField   champDate;
    @FXML private TextField   champHeure;

    // Champs de réservation
<<<<<<< HEAD
    @FXML private TextField        champNomClient;
    @FXML private TextField        champPrenomClient;
    @FXML private TextField        champNbPlaces;
    @FXML private ComboBox<String> comboTarif;
=======
    @FXML private TextField   champNomClient;
    @FXML private TextField   champPrenomClient;
    @FXML private TextField   champNbPlaces;
    @FXML private ComboBox<String> comboTarif;
    @FXML private Label       labelPlacesChoisies;

    // Zones de gestion des séances (masquées pour le caissier)
    @FXML private VBox        boxFormSeance;
    @FXML private VBox        boxBoutonsSeance;
>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290

    @FXML private Label       labelTitreFormulaire;
    @FXML private Label       labelMessage;

    // ───── Service & état ─────────────────────────────────────────────────
    private final SeanceService seanceService = new SeanceService();
    private final FilmService filmService = new FilmService();
    private final CompteService compteService = new CompteService();
    /** id du film -> titre, pour afficher le nom du film dans le tableau */
    private final Map<Integer, String> titresFilms = new HashMap<>();
    private int idSeanceSelectionne = -1;
    private int placesDispoSelectionnee = 0;
    private modele.Compte compteConnecte;

    /** Places choisies sur le plan, en attente du clic sur « Confirmer la réservation » */
    private final List<String> placesChoisies = new ArrayList<>();

    public void setCompteConnecte(modele.Compte compte) {
        this.compteConnecte = compte;

        // Le caissier ne peut que réserver : on masque ajout / modification / suppression
        boolean gestionAutorisee = !compteService.estCaissier(compte);
        boxFormSeance.setVisible(gestionAutorisee);
        boxFormSeance.setManaged(gestionAutorisee);
        boxBoutonsSeance.setVisible(gestionAutorisee);
        boxBoutonsSeance.setManaged(gestionAutorisee);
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
        colIdSalle.setCellValueFactory(data ->
                new SimpleIntegerProperty(data.getValue().getIdSalle()).asObject());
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

<<<<<<< HEAD
        // Remplir le ComboBox des tarifs depuis le service métier
        if (comboTarif != null) {
            comboTarif.setItems(FXCollections.observableArrayList(
                    seanceService.getTarifsAffichage()
            ));
            comboTarif.getSelectionModel().selectFirst();
        }
=======
        // Liste des tarifs / statuts client chargée depuis le service métier
        comboTarif.setItems(FXCollections.observableArrayList(
                seanceService.getTarifsAffichage()));
        comboTarif.getSelectionModel().selectFirst();
>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290

        chargerSeances();
    }

    // ───── Chargement ─────────────────────────────────────────────────────
<<<<<<< HEAD
=======

    /** Recharge la correspondance id film -> titre. */
    private void chargerTitresFilms() {
        try {
            titresFilms.clear();
            for (modele.Film f : filmService.getAllFilms()) {
                titresFilms.put(f.getIdFilm(), f.getTitre());
            }
        } catch (Exception e) {
            System.err.println("Impossible de charger les titres des films : " + e.getMessage());
        }
    }

>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290
    private void chargerSeances() {
        chargerTitresFilms();
        try {
            List<Seance> seances = seanceService.getAllSeances();
            tableSeances.setItems(FXCollections.observableArrayList(seances));
            // Resélectionne la séance active si elle est toujours dans la liste
            if (idSeanceSelectionne > 0) {
                for (Seance item : seances) {
                    if (item.getIdSeance() == idSeanceSelectionne) {
                        tableSeances.getSelectionModel().select(item);
                        break;
                    }
                }
            }
        } catch (Exception e) {
            afficherMessage("Erreur de chargement : " + e.getMessage(), true);
        }
    }

    // ───── Actions FXML ───────────────────────────────────────────────────
    @FXML
    private void handleRafraichir() {
        viderFormulaire();
        chargerSeances();
        afficherMessage("", false);
    }

    @FXML
    private void handleFiltrerDate() {
        String date = champFiltreDate.getText().trim();
        if (date.isEmpty()) {
            chargerSeances();
            return;
        }
        try {
            chargerTitresFilms();
            List<Seance> seances = seanceService.getSeancesParDate(date);
            tableSeances.setItems(FXCollections.observableArrayList(seances));
        } catch (Exception e) {
            afficherMessage("Erreur filtre : " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleSelectionSeance(MouseEvent event) {
        Seance s = tableSeances.getSelectionModel().getSelectedItem();
        if (s == null) return;

        if (s.getIdSeance() != idSeanceSelectionne) {
            viderPlacesChoisies();
        }
        idSeanceSelectionne = s.getIdSeance();
        placesDispoSelectionnee = s.getPlacesDispo();
<<<<<<< HEAD

=======
>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290
        champIdFilm.setText(String.valueOf(s.getIdFilm()));
        champIdSalle.setText(String.valueOf(s.getIdSalle()));
        champDate.setText(s.getDateSeance());
        champHeure.setText(s.getHeure());
<<<<<<< HEAD

=======
>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290
        labelTitreFormulaire.setText("Modifier la séance");
        afficherMessage("Séance #" + s.getIdSeance() + " sélectionnée.", false);
    }

    @FXML
    private void handleAjouter() {
        try {
<<<<<<< HEAD
=======
            compteService.verifierDroitGestion(compteConnecte);
>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290
            // Les places sont calculées automatiquement selon la capacité de la salle
            seanceService.ajouterSeance(
                    champIdFilm.getText().trim(),
                    champIdSalle.getText().trim(),
                    champDate.getText().trim(),
                    champHeure.getText().trim()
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
        if (idSeanceSelectionne < 0) {
            afficherMessage("Sélectionnez une séance dans le tableau.", true);
            return;
        }
        try {
<<<<<<< HEAD
=======
            compteService.verifierDroitGestion(compteConnecte);
>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290
            seanceService.modifierSeance(
                    idSeanceSelectionne,
                    champIdFilm.getText().trim(),
                    champIdSalle.getText().trim(),
                    champDate.getText().trim(),
                    champHeure.getText().trim(),
                    placesDispoSelectionnee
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
                    compteService.verifierDroitGestion(compteConnecte);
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
            afficherMessage("Sélectionnez d'abord une séance dans le tableau.", true);
            return;
        }
        String nom = champNomClient.getText().trim();
        String prenom = champPrenomClient.getText().trim();
        String nbPlaces = champNbPlaces.getText().trim();
<<<<<<< HEAD
        String choixTarif = (comboTarif != null) ? comboTarif.getValue() : null;
=======
        String tarif = comboTarif.getValue() != null ? comboTarif.getValue() : "NORMAL";
>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290

        if (compteConnecte == null) {
            compteConnecte = new modele.Compte(1, "gestionnaire", "", "gestionnaire");
        }

        try {
<<<<<<< HEAD
            boolean succes = seanceService.reserverPlaces(
                    idSeanceSelectionne, nom, prenom, nbPlaces, choixTarif, compteConnecte
            );

            if (succes) {
                String categorie = seanceService.extraireCategorieTarif(choixTarif);
                double total = seanceService.calculerMontant(categorie, Integer.parseInt(nbPlaces));
                afficherMessage("✔ Réservation effectuée pour " + prenom + " " + nom
                        + " (" + categorie + " - Total : " + (int) total + " Rs) !", false);
                champNomClient.clear();
                champPrenomClient.clear();
                champNbPlaces.clear();
                if (comboTarif != null) {
                    comboTarif.getSelectionModel().selectFirst();
                }
                chargerSeances();
=======
            boolean succes;
            if (!placesChoisies.isEmpty()) {
                // Places choisies sur le plan : on les réserve maintenant, au clic sur Confirmer
                succes = seanceService.reserverPlacesChoisies(
                        idSeanceSelectionne, nom, prenom, placesChoisies, tarif, compteConnecte);
            } else {
                succes = seanceService.reserverPlaces(
                        idSeanceSelectionne, nom, prenom, nbPlaces, tarif, compteConnecte);
            }

            if (succes) {
                String categorie = seanceService.normaliserCategorie(tarif);
                int nb = placesChoisies.isEmpty() ? Integer.parseInt(nbPlaces) : placesChoisies.size();
                double total = seanceService.calculerMontant(categorie, nb);
                String detail = placesChoisies.isEmpty() ? "" : " (places " + String.join(", ", placesChoisies) + ")";
                afficherMessage("✔ Réservation confirmée pour " + prenom + " " + nom
                        + detail + " — " + categorie + " (" + (int) total + " Rs).", false);
                champNomClient.clear();
                champPrenomClient.clear();
                champNbPlaces.clear();
                viderPlacesChoisies();
                comboTarif.getSelectionModel().selectFirst();
                chargerSeances(); // Met à jour le nombre de places restantes
>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290
            } else {
                afficherMessage("Échec de la réservation.", true);
            }
        } catch (Exception e) {
            afficherMessage("Erreur : " + e.getMessage(), true);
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
<<<<<<< HEAD
        String nom = champNomClient.getText().trim();
        String prenom = champPrenomClient.getText().trim();
        String choixTarif = (comboTarif != null) ? comboTarif.getValue() : null;

        if (compteConnecte == null) {
            compteConnecte = new modele.Compte(1, "gestionnaire", "", "gestionnaire");
        }
=======

>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290
        try {
            // Validation métier du client avant d'ouvrir le plan
            seanceService.validerClient(nom, prenom);

            int capacite = seanceService.getCapaciteSalle(s.getIdSalle());
            Set<String> occupees = seanceService.getPlacesOccupees(s.getIdSeance());
            String titre = "Séance #" + s.getIdSeance() + " — " + s.getDateSeance() + " à " + s.getHeure();
            List<String> choix = PlanSalleDialog.afficher(
                    tableSeances.getScene().getWindow(), titre, capacite, occupees);
            if (choix.isEmpty()) {
                return; // annulé : on garde l'éventuel choix précédent
            }
<<<<<<< HEAD
            boolean succes = seanceService.reserverPlacesChoisies(
                    s.getIdSeance(), nom, prenom, choix, choixTarif, compteConnecte);
            if (succes) {
                String categorie = seanceService.extraireCategorieTarif(choixTarif);
                double total = seanceService.calculerMontant(categorie, choix.size());
                afficherMessage("✔ Places " + String.join(", ", choix)
                        + " réservées pour " + prenom + " " + nom
                        + " (" + categorie + " - Total : " + (int) total + " Rs) !", false);
                champNomClient.clear();
                champPrenomClient.clear();
                champNbPlaces.clear();
                if (comboTarif != null) {
                    comboTarif.getSelectionModel().selectFirst();
                }
                chargerSeances();
            } else {
                afficherMessage("Échec de la réservation.", true);
            }
=======

            placesChoisies.clear();
            placesChoisies.addAll(choix);
            idSeanceSelectionne = s.getIdSeance();

            // Le nombre de places suit le plan
            champNbPlaces.setText(String.valueOf(choix.size()));
            champNbPlaces.setDisable(true);
            labelPlacesChoisies.setText("Places choisies : " + String.join(", ", choix)
                    + "\n(cliquez sur « Confirmer la réservation » pour valider)");
            afficherMessage("Places sélectionnées, pas encore réservées.", false);
>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290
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
            afficherMessage("Sélectionnez une séance pour voir ses réservations.", true);
            return;
        }
        try {
            List<modele.Reservation> reservations = seanceService.getReservationsParSeance(idSeanceSelectionne);
            if (reservations.isEmpty()) {
                Alert info = new Alert(Alert.AlertType.INFORMATION);
                info.setTitle("Réservations - Séance #" + idSeanceSelectionne);
                info.setHeaderText("Aucune réservation");
                info.setContentText("Il n'y a actuellement aucune réservation pour cette séance.");
                info.showAndWait();
                return;
            }
<<<<<<< HEAD
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("%-6s | %-20s | %-6s | %-10s | %-10s\n",
                    "ID Res", "Client", "Places", "Tarif", "Montant"));
            sb.append("----------------------------------------------------------------\n");
            for (modele.Reservation r : reservations) {
                sb.append(String.format("#%-5d | %-20s | %-6d | %-10s | %.0f Rs\n",
=======

            int totalPlaces = 0;
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("%-6s | %-18s | %-6s | %-9s | %-8s | %s\n",
                    "ID Res", "Client", "Places", "Tarif", "Montant", "N° des places"));
            sb.append("-".repeat(78)).append("\n");
            for (modele.Reservation r : reservations) {
                String numeros = (r.getNumerosPlaces() == null || r.getNumerosPlaces().isEmpty())
                        ? "(non attribuées)" : r.getNumerosPlaces();
                sb.append(String.format("#%-5d | %-18s | %-6d | %-9s | %-6.0f Rs | %s\n",
>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290
                        r.getIdReservation(),
                        r.getPrenomClient() + " " + r.getNomClient(),
                        r.getNbPlaces(),
                        r.getCategorieTarif(),
<<<<<<< HEAD
                        r.getMontantTotal()));
            }
=======
                        r.getMontantTotal(),
                        numeros));
                totalPlaces += r.getNbPlaces();
            }
            sb.append("-".repeat(78)).append("\n");
            sb.append("Total : ").append(totalPlaces).append(" place(s) réservée(s)\n");

>>>>>>> 4312fcb3f729fbf89a8bd6aa1f80b9294b661290
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Réservations - Séance #" + idSeanceSelectionne);
            alert.setHeaderText("Liste des réservations (" + reservations.size() + ") :");
            TextArea textArea = new TextArea(sb.toString());
            textArea.setEditable(false);
            textArea.setWrapText(false);
            textArea.setPrefWidth(620);
            textArea.setPrefHeight(300);
            textArea.setStyle("-fx-font-family: monospace;");
            alert.getDialogPane().setContent(textArea);
            alert.showAndWait();
        } catch (Exception e) {
            afficherMessage("Erreur : " + e.getMessage(), true);
        }
    }

    // ───── Utilitaires ────────────────────────────────────────────────────
    private void viderFormulaire() {
        idSeanceSelectionne = -1;
        placesDispoSelectionnee = 0;
        champIdFilm.clear();
        champIdSalle.clear();
        champDate.clear();
        champHeure.clear();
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