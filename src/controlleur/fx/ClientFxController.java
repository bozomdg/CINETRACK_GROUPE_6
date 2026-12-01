package controlleur.fx;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import modele.Client;
import modele.Compte;
import service.ClientService;
import exception.ValidationException;

public class ClientFxController {
    @FXML private ListView<Client> clients;
    @FXML private TextField recherche, nom, prenom, email, telephone;
    @FXML private Label message, titre;
    @FXML private Button supprimer;

    private final ClientService service=new ClientService();
    private Compte acteur;

    @FXML private void initialize() {
        clients.getSelectionModel().selectedItemProperty().addListener((o,a,c)->{
            if (c==null) return;
            titre.setText("Client #" + c.id());
            nom.setText(c.nom()); prenom.setText(c.prenom());
            email.setText(c.email()==null ? "" : c.email());
            telephone.setText(c.telephone()==null ? "" : c.telephone());
        });
    }

    public void setCompteConnecte(Compte compte) {
        acteur=compte;
        supprimer.setVisible(compte!=null && "admin".equalsIgnoreCase(compte.getRole()));
        supprimer.setManaged(supprimer.isVisible());
        charger();
    }

    @FXML private void charger() {
        try {
            clients.getItems().setAll(service.rechercher(acteur,recherche.getText()));
            vider();
        } catch(ValidationException e) { message.setText(e.getMessage()); }
    }

    @FXML private void vider() {
        clients.getSelectionModel().clearSelection();
        titre.setText("Nouvelle fiche");
        nom.clear(); prenom.clear(); email.clear(); telephone.clear(); message.setText("");
    }

    @FXML private void enregistrer() {
        Client client=clients.getSelectionModel().getSelectedItem();
        try {
            service.enregistrer(acteur,client==null?0:client.id(),nom.getText(),prenom.getText(),email.getText(),telephone.getText());
            charger();
            message.setText("Fiche enregistrée.");
        } catch(ValidationException e) { message.setText(e.getMessage()); }
    }

    @FXML private void supprimer() {
        Client client=clients.getSelectionModel().getSelectedItem();
        if (client==null) { message.setText("Sélectionnez une fiche."); return; }
        Alert confirmation=new Alert(Alert.AlertType.CONFIRMATION,"Supprimer la fiche #" + client.id() + " ?",ButtonType.OK,ButtonType.CANCEL);
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK) return;
        try { service.supprimer(acteur,client.id()); charger(); message.setText("Fiche supprimée."); }
        catch(ValidationException e) { message.setText(e.getMessage()); }
    }
}
