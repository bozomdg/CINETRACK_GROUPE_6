package controlleur.fx;

import java.net.URL;
import java.util.ResourceBundle;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import modele.Compte;
import modele.Statistiques;
import modele.Statistiques.LigneFilm;
import modele.Statistiques.LigneSeance;
import service.StatistiqueService;

/**
 * Contrôleur de la vue Statistiques (statistiques.fxml).
 * Vue en LECTURE SEULE : aucun ajout, modification ni suppression.
 */
public class StatistiqueFxController implements Initializable {

    @FXML private Label valFilms;
    @FXML private Label valSalles;
    @FXML private Label valSeances;
    @FXML private Label valReservations;
    @FXML private Label valBillets;
    @FXML private Label valRecette;
    @FXML private Label labelMessage;

    @FXML private TableView<LigneFilm> tableFilms;
    @FXML private TableColumn<LigneFilm, String>  colFilmTitre;
    @FXML private TableColumn<LigneFilm, Integer> colFilmBillets;
    @FXML private TableColumn<LigneFilm, String>  colFilmRecette;

    @FXML private TableView<LigneSeance> tableSeances;
    @FXML private TableColumn<LigneSeance, Integer> colSeanceId;
    @FXML private TableColumn<LigneSeance, String>  colSeanceFilm;
    @FXML private TableColumn<LigneSeance, String>  colSeanceSalle;
    @FXML private TableColumn<LigneSeance, String>  colSeanceDate;
    @FXML private TableColumn<LigneSeance, Integer> colSeanceCapacite;
    @FXML private TableColumn<LigneSeance, Integer> colSeanceVendues;
    @FXML private TableColumn<LigneSeance, String>  colSeanceTaux;

    private final StatistiqueService service = new StatistiqueService();
    private Compte compteConnecte;

    /** Appelé par MainFxController juste après le chargement du FXML. */
    public void setCompteConnecte(Compte compte) {
        this.compteConnecte = compte;
        charger();
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        colFilmTitre.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().titre()));
        colFilmBillets.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().billets()).asObject());
        colFilmRecette.setCellValueFactory(d -> new SimpleStringProperty(formaterMontant(d.getValue().recette())));

        colSeanceId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().idSeance()).asObject());
        colSeanceFilm.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().film()));
        colSeanceSalle.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().salle()));
        colSeanceDate.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().dateHeure()));
        colSeanceCapacite.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().capacite()).asObject());
        colSeanceVendues.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().vendues()).asObject());
        colSeanceTaux.setCellValueFactory(d -> new SimpleStringProperty(
                String.format("%.0f %%", d.getValue().taux())));
    }

    @FXML
    private void handleRafraichir() {
        charger();
    }

    private void charger() {
        try {
            Statistiques s = service.chargerStatistiques(compteConnecte);

            valFilms.setText(String.valueOf(s.nbFilms()));
            valSalles.setText(String.valueOf(s.nbSalles()));
            valSeances.setText(String.valueOf(s.nbSeances()));
            valReservations.setText(String.valueOf(s.nbReservations()));
            valBillets.setText(String.valueOf(s.nbBillets()));
            valRecette.setText(formaterMontant(s.recetteTotale()) + " Rs");

            tableFilms.setItems(FXCollections.observableArrayList(s.parFilm()));
            tableSeances.setItems(FXCollections.observableArrayList(s.parSeance()));
            afficherMessage("", false);
        } catch (Exception e) {
            afficherMessage(e.getMessage(), true);
        }
    }

    private String formaterMontant(double montant) {
        return String.format("%,.0f", montant);
    }

    private void afficherMessage(String message, boolean estErreur) {
        labelMessage.setText(message);
        labelMessage.getStyleClass().removeAll("label-erreur", "label-succes");
        if (!message.isEmpty()) {
            labelMessage.getStyleClass().add(estErreur ? "label-erreur" : "label-succes");
        }
    }
}
