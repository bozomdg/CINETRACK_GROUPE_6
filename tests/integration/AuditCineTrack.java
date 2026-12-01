import connexion.DatabaseConnection;
import controlleur.fx.MainFxController;
import controlleur.fx.SeanceFxController;
import dao.ReservationDaoImpl;
import exception.ValidationException;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.stage.Window;
import modele.*;
import service.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public class AuditCineTrack extends Application {
    interface Action { void executer() throws Exception; }

    private static void ok(boolean resultat, String message) {
        if (!resultat) throw new AssertionError(message);
    }

    private static void refuse(Action action, String message) throws Exception {
        try { action.executer(); throw new AssertionError(message); }
        catch (ValidationException ouSql) { /* refus métier attendu */ }
    }

    private static void sql(String sql) throws Exception {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.execute();
        }
    }

    private static int nombre(String sql) throws Exception {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static FXMLLoader vue(String nom) {
        return new FXMLLoader(AuditCineTrack.class.getResource("/fxml/" + nom + ".fxml"));
    }

    private static Button bouton(Parent root, String titre) {
        root.applyCss();
        return root.lookupAll(".button").stream().filter(n -> n instanceof Button).map(n -> (Button)n)
                .filter(b -> b.getText().strip().equals(titre)).findFirst()
                .orElseThrow(() -> new AssertionError("Bouton absent : " + titre));
    }

    private void migration() throws Exception {
        try (Connection c = DatabaseConnection.getConnection()) {
            ok(c.getCatalog().matches("ct_audit_[0-9a-f]{14}"), "Base temporaire requise");
        }
        sql(Files.readString(Path.of("src/sql/cinetrack 1.sql")));
        // Simule également une base créée avant le plan de salle et les suppressions logiques.
        sql("DROP TABLE place_reservee; ALTER TABLE film DROP COLUMN is_deleted;"
                + " ALTER TABLE salle DROP COLUMN is_deleted; ALTER TABLE seance DROP COLUMN is_deleted;"
                + " ALTER TABLE utilisateur DROP COLUMN is_deleted;");
        int reserves = nombre("SELECT COUNT(*) FROM reservation");
        int comptes = nombre("SELECT COUNT(*) FROM utilisateur");
        int places = nombre("SELECT SUM(place_dispo) FROM seance");
        for (int passe=0; passe<2; passe++) {
            sql(Files.readString(Path.of("src/sql/migrations/001-billetterie-et-comptes.sql")));
            sql(Files.readString(Path.of("src/sql/migrations/002-tarifs-complementaires.sql")));
        }
        ok(nombre("SELECT COUNT(*) FROM reservation")==reserves,"réservations modifiées par la migration");
        ok(nombre("SELECT COUNT(*) FROM utilisateur")==comptes,"comptes modifiés par la migration");
        ok(nombre("SELECT SUM(place_dispo) FROM seance")==places,"places décomptées deux fois");
        ok(nombre("SELECT COUNT(*) FROM billet")==11,"billets historiques attendus");
        System.out.println("OK migration (deux passages), conservation des données.");
    }

    private void planning(Compte admin) throws Exception {
        var service = new SeanceService();
        String jour = "2026-12-12";
        refuse(() -> service.ajouterSeance("2","4",jour,"14:00","41"),"salle de 40 surchargée");
        service.ajouterSeance("2","4",jour,"14:00","40"); // durée 88 min, fin 15:28
        refuse(() -> service.ajouterSeance("2","4",jour,"15:00","40"),"chevauchement accepté");
        service.ajouterSeance("2","4",jour,"15:28","40");
        service.ajouterSeance("2","3",jour,"15:00","80");
        var parSalle = service.rechercherSeances(jour,4,2);
        ok(parSalle.size()==2 && service.rechercherSeances(jour,3,2).size()==1,"filtres combinés");
        int id=parSalle.getLast().getIdSeance();
        refuse(() -> service.modifierSeance(id,"2","4",jour,"15:20","40"),"modification en conflit");
        service.modifierSeance(id,"2","4",jour,"15:28","40");
        service.ajouterSeance("2","4",jour,"23:45","40");
        refuse(() -> service.ajouterSeance("2","4","2026-12-13","00:10","40"),"conflit après minuit");
        service.supprimerSeance(id);
        service.ajouterSeance("2","4",jour,"15:28","40");
        System.out.println("OK planning (capacité, chevauchement, modification, minuit, créneau réutilisé).");
    }

    private void habilitations(Compte admin, Compte caissier) throws Exception {
        var comptes=new CompteService();
        comptes.ajouterGestionnaire("audit-test","Demo-test-seulement","caissier");
        int id=comptes.authentifier("audit-test","Demo-test-seulement").getId();
        refuse(() -> comptes.authentifier("audit-test","inadéquat"),"mauvais mot de passe accepté");
        comptes.authentifier("audit-test","Demo-test-seulement");
        ok(nombre("SELECT tentatives_echouees FROM utilisateur WHERE id_user="+id)==0,"compteur non réinitialisé");
        for (int i=0;i<3;i++) refuse(() -> comptes.authentifier("audit-test","inadéquat"),"mot de passe accepté");
        refuse(() -> comptes.authentifier("audit-test","Demo-test-seulement"),"compte encore accessible");
        refuse(() -> comptes.debloquer(caissier,id),"déblocage par caissier accepté");
        comptes.debloquer(admin,id);
        comptes.authentifier("audit-test","Demo-test-seulement");
        refuse(() -> new FilmService().supprimerFilm(caissier,2),"suppression film par caissier");
        refuse(() -> new SalleService().supprimerSalle(caissier,2),"suppression salle par caissier");
        var fs=new FilmService();
        fs.ajouterFilm("Film de contrôle","Action","95","");
        var film=fs.getAllFilms().stream().filter(f->f.getTitre().equals("Film de contrôle")).findFirst().orElseThrow();
        fs.supprimerFilm(admin,film.getIdFilm());
        ok(nombre("SELECT COUNT(*) FROM log WHERE action LIKE 'Suppression Film #%'" )>=1,"suppression non journalisée");
        System.out.println("OK blocage après 3 échecs, déblocage admin, droits et journaux.");
    }

    private void billetterie(Stage stage, Compte caissier) throws Exception {
        var clients=new ClientService();
        clients.enregistrer(caissier,0,"Audit","Ciné","audit@example.test","+230 5858 0000");
        Client client=clients.rechercher(caissier,"audit@example.test").getFirst();
        clients.enregistrer(caissier,client.id(),"Audit","Ciné","audit@example.test","+230 5858 0001");

        FXMLLoader f=vue("seances");
        Parent page=f.load();
        ((SeanceFxController)f.getController()).setCompteConnecte(caissier);
        stage.setScene(new Scene(page,1150,820)); stage.show();
        var widgets=f.getNamespace();
        @SuppressWarnings("unchecked") var table=(TableView<Seance>)widgets.get("tableSeances");
        @SuppressWarnings("unchecked") var tarifs=(ComboBox<Tarif>)widgets.get("comboTarif");
        @SuppressWarnings("unchecked") var fiches=(ComboBox<Client>)widgets.get("clientExistant");
        ok(tarifs.getItems().size()==6,"grille tarifaire");
        Seance seance=table.getItems().stream().filter(s->s.getDateSeance().equals("2026-12-12")).findFirst().orElseThrow();
        table.getSelectionModel().select(seance);
        int id=seance.getIdSeance();
        int initial=seance.getPlacesDispo();
        fiches.getSelectionModel().select(client);
        tarifs.getSelectionModel().select(tarifs.getItems().stream().filter(t->t.categorie().equals("ETUDIANT")).findFirst().orElseThrow());

        Throwable[] erreur={null};
        Platform.runLater(()->{
            Window fenetre=Window.getWindows().stream().filter(w->w!=stage && w.isShowing()).findFirst().orElse(null);
            try {
                ok(fenetre!=null,"plan absent");
                var panneau=(DialogPane)fenetre.getScene().getRoot();
                var grille=(GridPane)((ScrollPane)((VBox)panneau.getContent()).getChildren().get(1)).getContent();
                ((ToggleButton)grille.getChildren().get(1)).fire();
                ((ToggleButton)grille.getChildren().get(2)).fire();
                bouton(panneau,"Valider les places").fire();
            } catch(Throwable e) { erreur[0]=e; if(fenetre!=null) fenetre.hide(); }
        });
        bouton(page,"Choisir les places sur le plan").fire();
        if(erreur[0]!=null) throw new AssertionError(erreur[0]);
        ok(((Label)widgets.get("totalReservation")).getText().contains("500"),"total de deux places");
        ok(nombre("SELECT place_dispo FROM seance WHERE id_seance="+id)==initial,"réservation avant confirmation");
        bouton(page,"Confirmer la réservation").fire();
        var dao=new ReservationDaoImpl();
        Reservation r=dao.findBySeance(id).getFirst();
        ok(r.getCategorieTarif().equals("ETUDIANT"),"tarif enregistré");
        ok(r.getBillets().split(", ").length==2,"numéros des billets");
        ok(dao.findPlacesOccupees(id).equals(Set.of("A1","A2")),"sièges numérotés");
        try {
            new SeanceService().reserverPlacesChoisies(id,"Audit","Ciné",List.of("A1"),"NORMAL",client.id(),caissier);
            throw new AssertionError("un siège a été réservé deux fois");
        } catch(SQLException attendu) { }
        ok(nombre("SELECT place_dispo FROM seance WHERE id_seance="+id)==initial-2,"compteur après échec");
        new SeanceService().annulerReservation(r.getIdReservation(),caissier);
        refuse(() -> new SeanceService().annulerReservation(r.getIdReservation(),caissier),"double annulation");
        ok(dao.findBySeance(id).getFirst().getStatut().equals("ANNULEE"),"annulation sans historique");
        ok(dao.findPlacesOccupees(id).isEmpty(),"sièges encore occupés");
        ok(nombre("SELECT place_dispo FROM seance WHERE id_seance="+id)==initial,"capacité non restaurée");

        new SeanceService().reserverPlaces(id,"Audit","Ciné","1","SENIOR",client.id(),caissier);
        ok(dao.findBySeance(id).getFirst().getCategorieTarif().equals("SENIOR"),"tarif de la réservation simple");
        refuse(() -> new SeanceService().reserverPlaces(id,"Audit","Ciné","0","NORMAL",client.id(),caissier),"quantité nulle");
        try {
            new SeanceService().reserverPlaces(id,"Audit","Ciné","500","NORMAL",client.id(),caissier);
            throw new AssertionError("dépassement du nombre de places");
        } catch(SQLException attendu) { }
        ok(nombre("SELECT place_dispo FROM seance WHERE id_seance="+id)==initial-1,"trigger de disponibilité");
        System.out.println("OK JavaFX : fiche client, plan, tarif, billets, double réservation et annulation.");
    }

    private void statistiquesEtAvis(Compte admin, Compte caissier, Compte manager) throws Exception {
        var avis=new AvisService();
        int id=nombre("SELECT MIN(id_reservation) FROM reservation WHERE id_seance=1");
        avis.ajouter(caissier,id,4,"Bonne projection");
        refuse(() -> avis.ajouter(caissier,id,1,"Deuxième avis"),"avis dupliqué");
        ok(new FilmService().getFilmById(1).getNote()==4.0,"note moyenne");
        var service=new StatistiqueService();
        LocalDate jour=LocalDate.of(2026,11,10);
        var stats=service.chargerStatistiques(manager,jour,jour);
        ok(stats.nbBillets()==9 && stats.recetteTotale()==2500 && stats.parSalle().size()==2,"recette et occupation du 10/11");
        sql("UPDATE tarif SET prix=900 WHERE categorie='NORMAL'");
        ok(service.chargerStatistiques(admin,jour,jour).recetteTotale()==2500,"prix historique réécrit");
        Path fichier=Files.createTempFile("cinetrack-statistiques-", ".csv");
        try {
            service.exporterCsv(manager,fichier,stats,jour,jour);
            ok(Files.readString(fichier).contains("2500,00"),"export CSV manquant");
        } finally { Files.deleteIfExists(fichier); }
        refuse(() -> service.chargerStatistiques(caissier,jour,jour),"statistiques ouvertes au caissier");
        System.out.println("OK avis, moyenne, période, occupation, prix historique et export CSV.");
    }

    @Override public void start(Stage stage) {
        try {
            migration();
            var comptes=new CompteService();
            var admin=comptes.authentifier("admin","admin123");
            var caissier=comptes.authentifier("caissier","caissier123");
            var manager=comptes.authentifier("manager","manager123");
            planning(admin);
            habilitations(admin,caissier);
            billetterie(stage,caissier);
            statistiquesEtAvis(admin,caissier,manager);
            vue("connexion").load();
            vue("clients").load();
            vue("gestionnaires").load();
            vue("salles").load();
            FXMLLoader principal=vue("main");
            Parent racine=principal.load();
            stage.setScene(new Scene(racine,1150,820));
            ((MainFxController)principal.getController()).setCompteConnecte(manager);
            ok(principal.getNamespace().get("btnStatistiques") instanceof Button,"navigation statistiques absente");
            System.out.println("OK chargement FXML.");
        } catch(Throwable e) { e.printStackTrace(); System.exit(1); }
        finally { stage.close(); }
    }
    public static void main(String[] args) { launch(args); }
}
