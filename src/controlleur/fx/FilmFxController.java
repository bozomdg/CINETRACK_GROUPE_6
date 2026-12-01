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
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import modele.Compte;
import modele.Film;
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
    @FXML private ScrollPane panneauFormulaire;   // panneau de droite (formulaire)

    // ----- attributs -----
    private FilmService serviceFilm = new FilmService();
    private int idFilmSelectionne = -1;           // -1 = aucun film sélectionné

    private ObservableList<String> listeGenres = FXCollections.observableArrayList(
            "Action", "Comédie", "Drame", "Horreur",
            "Science-Fiction", "Thriller", "Animation",
            "Documentaire", "Romance", "Aventure");

    // Le caissier peut seulement consulter : on cache le formulaire
    // (appelée par MainFxController après le chargement du FXML)
    public void setCompteConnecte(Compte compte) {
        if (compte != null && compte.getRole().equalsIgnoreCase("caissier")) {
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
        labelMessage.setText("");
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
        afficherMessage("Film sélectionné : " + film.getTitre(), false);
    }

    // ----- ajouter / modifier / supprimer -----
    @FXML
    private void actionAjouter() {
        if (!champsValides()) {
            return;
        }
        try {
            serviceFilm.ajouterFilm(champTitre.getText().trim(), comboGenre.getValue(),
                    champDuree.getText().trim(), champSynopsis.getText().trim());
            viderFormulaire();
            chargerFilms();
            afficherMessage("Film ajouté avec succès.", false);   // en dernier, sinon il est effacé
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
        if (!champsValides()) {
            return;
        }
        try {
            serviceFilm.modifierFilm(idFilmSelectionne, champTitre.getText().trim(),
                    comboGenre.getValue(), champDuree.getText().trim(),
                    champSynopsis.getText().trim());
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
        alerte.setContentText("Cette action est irréversible.");
        Optional<ButtonType> reponse = alerte.showAndWait();

        if (reponse.isPresent() && reponse.get() == ButtonType.OK) {
            try {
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

    // vérifie que les champs obligatoires sont remplis
    private boolean champsValides() {
        if (champTitre.getText().trim().isEmpty()
                || comboGenre.getValue() == null
                || champDuree.getText().trim().isEmpty()) {
            afficherMessage("Titre, genre et durée sont obligatoires.", true);
            return false;
        }
        return true;
    }

    // remet le formulaire à zéro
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