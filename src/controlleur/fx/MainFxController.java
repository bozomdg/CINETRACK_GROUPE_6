package controlleur.fx;

import java.net.URL;
import java.util.ResourceBundle;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import modele.Compte;

/**
 * Contrôleur JavaFX de la fenêtre principale (main.fxml).
 * Gère la navigation entre les vues Films, Séances, Salles, Gestionnaires et Statistiques.
 * Le rôle "manager" n'a accès qu'aux Statistiques (lecture seule).
 */
public class MainFxController implements Initializable {

    // ───── Éléments FXML ──────────────────────────────────────────────────
    @FXML private Label      labelUser;
    @FXML private Label      labelRole;
    @FXML private Button     btnFilms;
    @FXML private Button     btnSeances;
    @FXML private Button     btnSalles;
    @FXML private Button     btnClients;
    @FXML private Button     btnGestionnaires;
    @FXML private Button     btnStatistiques;
    @FXML private Label      labelNavigation;
    @FXML private Label      labelAnalyse;
    @FXML private Label      labelAdministration;
    @FXML private BorderPane contentArea;   // Zone centrale où charger les sous-vues

    // ───── État ───────────────────────────────────────────────────────────
    /** Compte de l'utilisateur actuellement connecté */
    private Compte compteConnecte;

    /** Bouton de navigation actuellement actif */
    private Button boutonActif;

    // ───── Initialisation ─────────────────────────────────────────────────
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Initialisé via setCompteConnecte() après le chargement du FXML
    }

    /**
     * Appelé par ConnexionFxController après l'authentification.
     * Injecte le compte connecté et configure l'interface.
     */
    public void setCompteConnecte(Compte compte) {
        this.compteConnecte = compte;

        // Afficher les infos de l'utilisateur dans l'en-tête
        labelUser.setText(compte.getUsername());
        labelRole.setText(compte.getRole().toUpperCase());

        boolean estAdmin   = "admin".equalsIgnoreCase(compte.getRole());
        boolean estManager = "manager".equalsIgnoreCase(compte.getRole());

        // Gestionnaires : admin uniquement
        afficher(btnGestionnaires, estAdmin);
        afficher(labelAdministration, estAdmin);

        // Statistiques : manager uniquement
        afficher(btnStatistiques, estManager || estAdmin);
        afficher(labelAnalyse, estManager || estAdmin);

        // Films / Séances / Salles : tout le monde SAUF le manager
        afficher(btnFilms, !estManager);
        afficher(btnSeances, !estManager);
        afficher(btnSalles, !estManager);
        afficher(btnClients, !estManager);
        afficher(labelNavigation, !estManager);

        // Vue par défaut
        boutonActif = btnFilms;
        if (estManager) {
            activerBouton(btnStatistiques);
            chargerVue("/fxml/statistiques.fxml");
        } else {
            chargerVue("/fxml/films.fxml");
        }
    }

    /** Affiche ou masque complètement un élément de la barre latérale. */
    private void afficher(javafx.scene.Node noeud, boolean visible) {
        noeud.setVisible(visible);
        noeud.setManaged(visible);
    }

    private boolean estManager() {
        return compteConnecte != null && "manager".equalsIgnoreCase(compteConnecte.getRole());
    }

    // ───── Actions FXML (navigation) ──────────────────────────────────────

    /** Navigation vers la gestion des films */
    @FXML
    private void handleFilms() {
        if (estManager()) return;
        activerBouton(btnFilms);
        chargerVue("/fxml/films.fxml");
    }

    /** Navigation vers la gestion des séances */
    @FXML
    private void handleSeances() {
        if (estManager()) return;
        activerBouton(btnSeances);
        chargerVue("/fxml/seances.fxml");
    }

    /** Navigation vers la gestion des salles */
    @FXML
    private void handleSalles() {
        if (estManager()) return;
        activerBouton(btnSalles);
        chargerVue("/fxml/salles.fxml");
    }

    @FXML private void handleClients() {
        if (compteConnecte == null || estManager()) return;
        activerBouton(btnClients);
        chargerVue("/fxml/clients.fxml");
    }

    /** Navigation vers la gestion des gestionnaires (admin seulement) */
    @FXML
    private void handleGestionnaires() {
        if ("admin".equalsIgnoreCase(compteConnecte.getRole())) {
            activerBouton(btnGestionnaires);
            chargerVue("/fxml/gestionnaires.fxml");
        }
    }

    /** Navigation vers les statistiques (manager seulement, lecture seule) */
    @FXML
    private void handleStatistiques() {
        if (compteConnecte != null && (estManager() || compteConnecte.estAdministrateur())) {
            activerBouton(btnStatistiques);
            chargerVue("/fxml/statistiques.fxml");
        }
    }

    /** Déconnexion : ferme la fenêtre principale, ouvre la connexion */
    @FXML
    private void handleDeconnexion() {
        new service.CompteService().fermerSession(compteConnecte);
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/connexion.fxml")
            );
            Parent racine = loader.load();

            Scene scene = new Scene(racine, 440, 560);
            scene.getStylesheets().add(
                    getClass().getResource("/css/style.css").toExternalForm()
            );

            Stage stageConnexion = new Stage();
            stageConnexion.setTitle("CinéTrack — Authentification");
            stageConnexion.setScene(scene);
            stageConnexion.setResizable(false);
            stageConnexion.show();

            // Fermer la fenêtre principale
            Stage stageMain = (Stage) contentArea.getScene().getWindow();
            stageMain.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Quitte l'application */
    @FXML
    private void handleQuitter() {
        new service.CompteService().fermerSession(compteConnecte);
        Stage stage = (Stage) contentArea.getScene().getWindow();
        stage.close();
        System.exit(0);
    }

    // ───── Méthodes utilitaires ───────────────────────────────────────────

    /**
     * Charge un fichier FXML dans la zone centrale (contentArea).
     * @param cheminFxml chemin classpath du FXML (ex: "/fxml/films.fxml")
     */
    private void chargerVue(String cheminFxml) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(cheminFxml)
            );
            Parent vue = loader.load();

            // Injecter le compte connecté si le contrôleur le supporte
            Object controller = loader.getController();
            if (controller instanceof SeanceFxController seanceCtrl) {
                seanceCtrl.setCompteConnecte(compteConnecte);
            } else if (controller instanceof FilmFxController filmCtrl) {
                filmCtrl.setCompteConnecte(compteConnecte);
            } else if (controller instanceof SalleFxController salleCtrl) {
                salleCtrl.setCompteConnecte(compteConnecte);
            } else if (controller instanceof GestionnaireFxController gestCtrl) {
                gestCtrl.setCompteConnecte(compteConnecte);
            } else if (controller instanceof ClientFxController clientCtrl) {
                clientCtrl.setCompteConnecte(compteConnecte);
            } else if (controller instanceof StatistiqueFxController statCtrl) {
                statCtrl.setCompteConnecte(compteConnecte);
            }

            contentArea.setCenter(vue);
        } catch (Exception e) {
            System.err.println("Erreur chargement vue : " + cheminFxml);
            e.printStackTrace();
        }
    }

    /**
     * Met à jour les styles CSS des boutons de navigation
     * pour indiquer le bouton actif.
     */
    private void activerBouton(Button boutonCible) {
        // Désactiver l'ancien bouton actif
        if (boutonActif != null) {
            boutonActif.getStyleClass().remove("sidebar-btn-active");
            if (!boutonActif.getStyleClass().contains("sidebar-btn")) {
                boutonActif.getStyleClass().add("sidebar-btn");
            }
        }

        // Activer le nouveau bouton
        boutonCible.getStyleClass().remove("sidebar-btn");
        if (!boutonCible.getStyleClass().contains("sidebar-btn-active")) {
            boutonCible.getStyleClass().add("sidebar-btn-active");
        }

        boutonActif = boutonCible;
    }
}