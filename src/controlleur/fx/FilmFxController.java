package controlleur.fx;

import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import modele.Compte;
import modele.Film;
import service.CompteService;
import service.FilmService;

public class FilmFxController implements Initializable {

    // ----- éléments du fichier FXML -----
    @FXML private TableView<Film> tableFilms;
    @FXML private TableColumn<Film, Integer> colId;
    @FXML private TableColumn<Film, String> colTitre;
    @FXML private TableColumn<Film, String> colGenre;
    @FXML private TableColumn<Film, String> colDuree;
    @FXML private TableColumn<Film, String> colSynopsis;

    @FXML private ComboBox<String> comboFiltreGenre;
    @FXML private ComboBox<String> comboGenre;
    @FXML private TextField champTitre;
    @FXML private TextField champDuree;
    @FXML private TextField champSynopsis;

    @FXML private Label labelTitreFormulaire;
    @FXML private Label labelMessage;
    @FXML private VBox panneauFormulaire;   // le panneau de droite (formulaire)

    // ----- attributs -----
    private FilmService serviceFilm = new FilmService();
    private CompteService compteService = new CompteService();
    private Compte compteConnecte;
    private int idFilmSelectionne = -1;     // -1 = aucun film sélectionné

    private ObservableList<String> listeGenres = FXCollections.observableArrayList(
            "Action", "Comédie", "Drame", "Horreur",
            "Science-Fiction", "Thriller", "Animation",
            "Documentaire", "Romance", "Aventure");

    // Le caissier peut seulement consulter : on cache le formulaire
    public void setCompteConnecte(Compte compte) {
        this.compteConnecte = compte;
        if (compteService.estCaissier(compte)) {
            panneauFormulaire.setVisible(false);
            panneauFormulaire.setManaged(false);
        }
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // colonnes du tableau (le texte doit correspondre aux getters de Film)
        colId.setCellValueFactory(new PropertyValueFactory<>("idFilm"));
        colTitre.setCellValueFactory(new PropertyValueFactory<>("titre"));
        colGenre.setCellValueFactory(new PropertyValueFactory<>("genre"));
        colDuree.setCellValueFactory(new PropertyValueFactory<>("dureeFormatee"));
        colSynopsis.setCellValueFactory(new PropertyValueFactory<>("synopsis"));

        // liste des genres du formulaire
        comboGenre.setItems(listeGenres);

        // liste des genres du filtre
        ObservableList<String> genresFiltre = FXCollections.observableArrayList();
        genresFiltre.add("Tous les genres");
        genresFiltre.addAll(listeGenres);
        comboFiltreGenre.setItems(genresFiltre);
        comboFiltreGenre.setValue("Tous les genres");

        chargerFilms();
    }

    // ----- affichage des films -----
    private void chargerFilms() {
        try {
            String genre = comboFiltreGenre.getValue();
            List<Film> films;

            if (genre == null || genre.equals("Tous les genres")) {
                films = serviceFilm.recupererTousLesFilms();
            } else {
                films = serviceFilm.rechercherParGenre(genre);
            }
            tableFilms.setItems(FXCollections.observableArrayList(films));

        } catch (Exception e) {
            afficherMessage("Erreur de chargement : " + e.getMessage(), true);
        }
    }

    @FXML
    private void actionRafraichir() {
        viderFormulaire();
        chargerFilms();
    }

    @FXML
    private void actionFiltrer() {
        chargerFilms();
    }

    // clic sur une ligne du tableau : on remplit le formulaire
    @FXML
    private void actionSelectionFilm() {
        Film film = tableFilms.getSelectionModel().getSelectedItem();
        if (film == null) {
            return;
        }
        idFilmSelectionne = film.getIdFilm();
        champTitre.setText(film.getTitre());
        comboGenre.setValue(film.getGenre());
        champDuree.setText(film.getDureeFormatee());
        champSynopsis.setText(film.getSynopsis());
        labelTitreFormulaire.setText("Modifier le film");
    }

    // ----- ajouter / modifier / supprimer -----
    @FXML
    private void actionAjouter() {
        try {
            compteService.verifierDroitGestion(compteConnecte);
            serviceFilm.ajouterFilm(champTitre.getText(), comboGenre.getValue(),
                    champDuree.getText(), champSynopsis.getText());
            viderFormulaire();
            chargerFilms();
            afficherMessage("Film ajouté avec succès.", false);
        } catch (Exception e) {
            afficherMessage("Erreur : " + e.getMessage(), true);
        }
    }

    @FXML
    private void actionModifier() {
        if (idFilmSelectionne < 0) {
            afficherMessage("Sélectionnez un film dans le tableau.", true);
            return;
        }
        try {
            compteService.verifierDroitGestion(compteConnecte);
            serviceFilm.modifierFilm(idFilmSelectionne, champTitre.getText(),
                    comboGenre.getValue(), champDuree.getText(), champSynopsis.getText());
            viderFormulaire();
            chargerFilms();
            afficherMessage("Film modifié avec succès.", false);
        } catch (Exception e) {
            afficherMessage("Erreur : " + e.getMessage(), true);
        }
    }

    @FXML
    private void actionSupprimer() {
        if (idFilmSelectionne < 0) {
            afficherMessage("Sélectionnez un film dans le tableau.", true);
            return;
        }

        // confirmation avant de supprimer
        Alert alerte = new Alert(Alert.AlertType.CONFIRMATION);
        alerte.setTitle("Confirmation");
        alerte.setHeaderText("Supprimer ce film ?");
        Optional<ButtonType> reponse = alerte.showAndWait();

        if (reponse.isPresent() && reponse.get() == ButtonType.OK) {
            try {
                compteService.verifierDroitGestion(compteConnecte);
                serviceFilm.supprimerFilm(idFilmSelectionne);
                viderFormulaire();
                chargerFilms();
                afficherMessage("Film supprimé.", false);
            } catch (Exception e) {
                afficherMessage("Erreur : " + e.getMessage(), true);
            }
        }
    }

    @FXML
    private void actionVider() {
        viderFormulaire();
    }

    // ----- méthodes utilitaires -----

    private void viderFormulaire() {
        idFilmSelectionne = -1;
        champTitre.clear();
        comboGenre.setValue(null);
        champDuree.clear();
        champSynopsis.clear();
        labelTitreFormulaire.setText("Ajouter un film");
        tableFilms.getSelectionModel().clearSelection();
        labelMessage.setText("");
    }

    // message en rouge si erreur, en vert sinon
    private void afficherMessage(String message, boolean estErreur) {
        labelMessage.setText(message);
        if (estErreur) {
            labelMessage.setStyle("-fx-text-fill: red;");
        } else {
            labelMessage.setStyle("-fx-text-fill: green;");
        }
    }
}