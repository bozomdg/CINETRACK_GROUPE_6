package controlleur.fx;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import modele.Compte;

/**
 * Contrôleur de la fenêtre principale (main.fxml).
 * Gère la navigation entre les vues Films, Séances, Salles,
 * Gestionnaires et Statistiques.
 * Le rôle "manager" n'a accès qu'aux Statistiques.
 */
public class MainFxController {

    // ───── Éléments FXML ─────
    @FXML private Label      labelUser;
    @FXML private Label      labelRole;
    @FXML private Button     btnFilms;
    @FXML private Button     btnSeances;
    @FXML private Button     btnSalles;
    @FXML private Button     btnGestionnaires;
    @FXML private Button     btnStatistiques;
    @FXML private Label      labelNavigation;
    @FXML private Label      labelAnalyse;
    @FXML private Label      labelAdministration;
    @FXML private BorderPane contentArea;   // zone où on charge les vues

    // ───── État ─────
    private Compte compteConnecte;
    private Button boutonActif;

    // ───── Rôles ─────
    private boolean estAdmin() {
        return compteConnecte != null && "admin".equalsIgnoreCase(compteConnecte.getRole());
    }

    private boolean estManager() {
        return compteConnecte != null && "manager".equalsIgnoreCase(compteConnecte.getRole());
    }

    // ───── Configuration après connexion ─────

    /** Appelé par ConnexionFxController après l'authentification. */
    public void setCompteConnecte(Compte compte) {
        this.compteConnecte = compte;

        labelUser.setText(compte.getUsername());
        labelRole.setText(compte.getRole().toUpperCase());

        // Gestionnaires : admin uniquement
        afficher(btnGestionnaires, estAdmin());
        afficher(labelAdministration, estAdmin());

        // Statistiques : manager uniquement
        afficher(btnStatistiques, estManager());
        afficher(labelAnalyse, estManager());

        // Films / Séances / Salles : tout le monde sauf le manager
        afficher(btnFilms, !estManager());
        afficher(btnSeances, !estManager());
        afficher(btnSalles, !estManager());
        afficher(labelNavigation, !estManager());

        // Vue par défaut
        boutonActif = btnFilms;
        if (estManager()) {
            naviguer(btnStatistiques, "/fxml/statistiques.fxml");
        } else {
            chargerVue("/fxml/films.fxml");
        }
    }

    /** Affiche ou masque complètement un élément du menu. */
    private void afficher(Node noeud, boolean visible) {
        noeud.setVisible(visible);
        noeud.setManaged(visible);
    }

    // ───── Actions de navigation ─────

    @FXML
    private void handleFilms() {
        if (!estManager()) {
            naviguer(btnFilms, "/fxml/films.fxml");
        }
    }

    @FXML
    private void handleSeances() {
        if (!estManager()) {
            naviguer(btnSeances, "/fxml/seances.fxml");
        }
    }

    @FXML
    private void handleSalles() {
        if (!estManager()) {
            naviguer(btnSalles, "/fxml/salles.fxml");
        }
    }

    @FXML
    private void handleGestionnaires() {
        if (estAdmin()) {
            naviguer(btnGestionnaires, "/fxml/gestionnaires.fxml");
        }
    }

    @FXML
    private void handleStatistiques() {
        if (estManager()) {
            naviguer(btnStatistiques, "/fxml/statistiques.fxml");
        }
    }

    /** Déconnexion : ouvre la fenêtre de connexion et ferme la principale. */
    @FXML
    private void handleDeconnexion() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/connexion.fxml"));
            Parent racine = loader.load();

            Scene scene = new Scene(racine, 440, 560);
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());

            Stage stageConnexion = new Stage();
            stageConnexion.setTitle("CinéTrack — Authentification");
            stageConnexion.setScene(scene);
            stageConnexion.setResizable(false);
            stageConnexion.show();

            // Fermer la fenêtre principale
            ((Stage) contentArea.getScene().getWindow()).close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Quitte l'application. */
    @FXML
    private void handleQuitter() {
        ((Stage) contentArea.getScene().getWindow()).close();
        System.exit(0);
    }

    // ───── Méthodes utilitaires ─────

    /** Met le bouton en surbrillance puis charge la vue. */
    private void naviguer(Button bouton, String cheminFxml) {
        activerBouton(bouton);
        chargerVue(cheminFxml);
    }

    /** Charge un FXML au centre et lui transmet le compte connecté. */
    private void chargerVue(String cheminFxml) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(cheminFxml));
            Parent vue = loader.load();

            // Donner le compte au contrôleur de la vue
            Object controller = loader.getController();
            if (controller instanceof SeanceFxController seanceCtrl) {
                seanceCtrl.setCompteConnecte(compteConnecte);
            } else if (controller instanceof FilmFxController filmCtrl) {
                filmCtrl.setCompteConnecte(compteConnecte);
            } else if (controller instanceof SalleFxController salleCtrl) {
                salleCtrl.setCompteConnecte(compteConnecte);
            } else if (controller instanceof StatistiqueFxController statCtrl) {
                statCtrl.setCompteConnecte(compteConnecte);
            }

            contentArea.setCenter(vue);
        } catch (Exception e) {
            System.err.println("Erreur chargement vue : " + cheminFxml);
            e.printStackTrace();
        }
    }

    /** Met en surbrillance le bouton actif (classe CSS "sidebar-btn-active"). */
    private void activerBouton(Button boutonCible) {
        if (boutonActif != null) {
            changerStyle(boutonActif, "sidebar-btn-active", "sidebar-btn");
        }
        changerStyle(boutonCible, "sidebar-btn", "sidebar-btn-active");
        boutonActif = boutonCible;
    }

    /** Retire une classe CSS d'un bouton et ajoute l'autre (sans doublon). */
    private void changerStyle(Button bouton, String ancienne, String nouvelle) {
        bouton.getStyleClass().remove(ancienne);
        if (!bouton.getStyleClass().contains(nouvelle)) {
            bouton.getStyleClass().add(nouvelle);
        }
    }
}