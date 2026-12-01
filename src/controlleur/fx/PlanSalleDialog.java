package controlleur.fx;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/**
 * Fenêtre affichant le plan de la salle de cinéma.
 * Blanc = libre, vert = sélectionné, rouge = déjà réservé.
 */
public class PlanSalleDialog {

    // ----- styles des fauteuils -----
    private static final String STYLE_BASE =
            "-fx-border-width: 1.2 1.2 2.8 1.2; "
            + "-fx-border-radius: 5 5 3 3; -fx-background-radius: 5 5 3 3; "
            + "-fx-font-size: 10px; -fx-font-weight: bold; -fx-padding: 0;";

    private static final String STYLE_LIBRE =
            "-fx-background-color: #ffffff; -fx-border-color: #8c959f; "
            + "-fx-text-fill: #343a40; -fx-cursor: hand; " + STYLE_BASE;

    private static final String STYLE_SELECTIONNE =
            "-fx-background-color: #28a745; -fx-border-color: #1e7e34; "
            + "-fx-text-fill: #ffffff; -fx-cursor: hand; " + STYLE_BASE;

    private static final String STYLE_OCCUPE =
            "-fx-background-color: #dc3545; -fx-border-color: #a71d2a; "
            + "-fx-text-fill: #ffffff; -fx-opacity: 0.85; " + STYLE_BASE;

    // ----- attributs partagés entre les méthodes -----
    // les fauteuils sont ajoutés dans l'ordre A1, A2, ... B1, B2, ...
    private List<ToggleButton> sieges = new ArrayList<>();
    private Label labelSelection = new Label("Aucune place sélectionnée");
    private Node boutonOk;

    /**
     * Affiche le plan et retourne la liste des places choisies
     * (liste vide si l'utilisateur annule).
     */
    public static List<String> afficher(Window parent, String titre, int capacite, Set<String> occupees) {
        PlanSalleDialog plan = new PlanSalleDialog();
        return plan.ouvrir(parent, titre, capacite, occupees);
    }

    private List<String> ouvrir(Window parent, String titre, int capacite, Set<String> occupees) {
        // fenêtre de dialogue
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Plan de la salle");
        dialog.setHeaderText(titre + "  (" + capacite + " places au total)");
        if (parent != null) {
            dialog.initOwner(parent);
        }
        dialog.getDialogPane().setStyle("-fx-background-color: #ffffff;");

        ButtonType btnValider = new ButtonType("Valider les places", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnValider, ButtonType.CANCEL);

        // le bouton "Valider" est grisé tant qu'aucune place n'est choisie
        boutonOk = dialog.getDialogPane().lookupButton(btnValider);
        boutonOk.setDisable(true);

        labelSelection.setStyle("-fx-font-weight: bold; -fx-text-fill: #343a40;");
        labelSelection.setWrapText(true);

        // dimensions adaptées à la capacité de la salle
        int placesParRangee = calculerPlacesParRangee(capacite);
        int nbRangees = (int) Math.ceil(capacite / (double) placesParRangee);
        int tailleSiege = (placesParRangee > 12) ? 26 : 30;
        double largeurEcran = Math.max(360, placesParRangee * (tailleSiege + 5) + 40);

        // les 4 parties de la fenêtre
        Label ecran = creerEcran(largeurEcran);
        GridPane grille = creerGrille(capacite, placesParRangee, nbRangees, tailleSiege, occupees);

        ScrollPane defilement = new ScrollPane(grille);
        defilement.setFitToWidth(true);
        defilement.setPrefViewportHeight(Math.min(420, Math.max(180, nbRangees * 34 + 30)));
        defilement.setStyle("-fx-background-color: #ffffff; -fx-background: #ffffff; "
                + "-fx-border-color: transparent;");

        HBox legende = creerLegende(capacite, occupees);

        VBox contenu = new VBox(14, ecran, defilement, legende, labelSelection);
        contenu.setAlignment(Pos.TOP_CENTER);
        contenu.setPadding(new Insets(14));
        contenu.setStyle("-fx-background-color: #ffffff;");
        contenu.setPrefWidth(placesParRangee > 12 ? 740 : 540);
        dialog.getDialogPane().setContent(contenu);

        // affichage et résultat
        Optional<ButtonType> reponse = dialog.showAndWait();
        if (reponse.isPresent() && reponse.get() == btnValider) {
            return placesChoisies();
        }
        return new ArrayList<>();
    }

    // ----- construction des éléments -----

    private Label creerEcran(double largeur) {
        Label ecran = new Label("É C R A N");
        ecran.setMinWidth(largeur);
        ecran.setAlignment(Pos.CENTER);
        ecran.setStyle("-fx-background-color: #2f3136; -fx-text-fill: #ffffff; "
                + "-fx-font-size: 10px; -fx-font-weight: bold; "
                + "-fx-background-radius: 0 0 10 10; -fx-padding: 4;");
        return ecran;
    }

    private GridPane creerGrille(int capacite, int placesParRangee, int nbRangees,
                                 int tailleSiege, Set<String> occupees) {
        GridPane grille = new GridPane();
        grille.setHgap(5);
        grille.setVgap(6);
        grille.setAlignment(Pos.CENTER);
        grille.setPadding(new Insets(12, 16, 12, 16));
        grille.setStyle("-fx-background-color: #ffffff;");

        int colonneAllee = placesParRangee / 2;   // l'allée est après ce fauteuil

        for (int r = 0; r < nbRangees; r++) {
            String lettre = String.valueOf((char) ('A' + r));   // 0 -> A, 1 -> B ...

            // lettre de la rangée à gauche
            Label etiquette = new Label(lettre);
            etiquette.setMinWidth(40);
            etiquette.setPadding(new Insets(0, 15, 0, 0));
            etiquette.setAlignment(Pos.CENTER_RIGHT);
            etiquette.setStyle("-fx-font-weight: bold; -fx-text-fill: #6c757d; -fx-font-size: 11px;");
            grille.add(etiquette, 0, r);

            // fauteuils de la rangée
            for (int n = 1; n <= placesParRangee; n++) {
                if (r * placesParRangee + n > capacite) {
                    break;   // on s'arrête exactement à la capacité
                }
                ToggleButton siege = creerSiege(lettre + n, n, tailleSiege, occupees);
                grille.add(siege, n, r);

                // allée centrale : marge à gauche du premier fauteuil du bloc de droite
                if (n == colonneAllee + 1) {
                    GridPane.setMargin(siege, new Insets(0, 0, 0, 27));
                }
            }
        }
        return grille;
    }

    private ToggleButton creerSiege(String numero, int n, int taille, Set<String> occupees) {
        ToggleButton siege = new ToggleButton(String.valueOf(n));
        siege.setUserData(numero);   // on garde le numéro de place (ex : "B3") dans le bouton
        siege.setPrefSize(taille, taille - 4);
        siege.setMinSize(taille, taille - 4);
        siege.setMaxSize(taille, taille - 4);

        if (occupees.contains(numero)) {
            siege.setDisable(true);
            siege.setStyle(STYLE_OCCUPE);
        } else {
            siege.setStyle(STYLE_LIBRE);
            siege.setOnAction(e -> clicSurSiege(siege));
        }
        sieges.add(siege);
        return siege;
    }

    private HBox creerLegende(int capacite, Set<String> occupees) {
        int nbLibres = Math.max(0, capacite - occupees.size());
        HBox legende = new HBox(18,
                pastille("#ffffff", "#8c959f", "Libre (" + nbLibres + ")"),
                pastille("#28a745", "#1e7e34", "Sélectionné"),
                pastille("#dc3545", "#a71d2a", "Réservé (" + occupees.size() + ")"));
        legende.setAlignment(Pos.CENTER);
        return legende;
    }

    private HBox pastille(String fond, String bordure, String texte) {
        Region carre = new Region();
        carre.setPrefSize(15, 14);
        carre.setMinSize(15, 14);
        carre.setStyle("-fx-background-color: " + fond + "; -fx-border-color: " + bordure
                + "; -fx-border-width: 1.2 1.2 2.5 1.2; -fx-border-radius: 3; -fx-background-radius: 3;");

        Label label = new Label(texte);
        label.setStyle("-fx-text-fill: #495057; -fx-font-size: 12px;");

        HBox box = new HBox(6, carre, label);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    // ----- gestion de la sélection -----

    // appelée quand on clique sur un fauteuil libre
    private void clicSurSiege(ToggleButton siege) {
        if (siege.isSelected()) {
            siege.setStyle(STYLE_SELECTIONNE);
        } else {
            siege.setStyle(STYLE_LIBRE);
        }

        List<String> places = placesChoisies();
        boutonOk.setDisable(places.isEmpty());

        if (places.isEmpty()) {
            labelSelection.setText("Aucune place sélectionnée");
        } else {
            labelSelection.setText(places.size() + " place(s) : " + String.join(", ", places));
        }
    }

    // parcourt les fauteuils (déjà dans l'ordre) et garde ceux qui sont sélectionnés
    private List<String> placesChoisies() {
        List<String> places = new ArrayList<>();
        for (ToggleButton siege : sieges) {
            if (siege.isSelected()) {
                places.add((String) siege.getUserData());
            }
        }
        return places;
    }

    // nombre de fauteuils par rangée selon la taille de la salle
    private int calculerPlacesParRangee(int capacite) {
        if (capacite <= 30) {
            return 8;
        }
        if (capacite <= 100) {
            return 10;
        }
        return 20;
    }
}