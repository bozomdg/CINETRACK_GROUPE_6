package service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Locale;
import dao.StatistiqueDaoImpl;
import dao.StatistiqueDaoInterface;
import exception.ValidationException;
import modele.Compte;
import modele.Statistiques;

public class StatistiqueService {
    private final StatistiqueDaoInterface dao=new StatistiqueDaoImpl();

    public Statistiques chargerStatistiques(Compte compte,LocalDate debut,LocalDate fin) throws ValidationException {
        verifierAcces(compte);
        if (debut!=null && fin!=null && debut.isAfter(fin))
            throw new ValidationException("La date de début doit précéder la date de fin.");
        try { return dao.charger(debut,fin); }
        catch(SQLException e) { throw new ValidationException("Impossible de charger les statistiques. Vérifiez la migration."); }
    }

    public void exporterCsv(Compte compte,Path fichier,Statistiques s,LocalDate debut,LocalDate fin)
            throws ValidationException,IOException {
        verifierAcces(compte);
        try (var sortie=Files.newBufferedWriter(fichier,StandardCharsets.UTF_8)) {
            sortie.write("\uFEFF");
            ligne(sortie,"Début",debut,"Fin",fin);
            ligne(sortie,"Séances","Réservations confirmées","Billets","Recette (Rs)");
            ligne(sortie,s.nbSeances(),s.nbReservations(),s.nbBillets(),montant(s.recetteTotale()));
            sortie.newLine();
            ligne(sortie,"Film","Billets","Recette (Rs)");
            for (var f:s.parFilm()) ligne(sortie,f.titre(),f.billets(),montant(f.recette()));
            sortie.newLine();
            ligne(sortie,"Salle","Capacité cumulée","Billets","Occupation (%)");
            for (var salle:s.parSalle()) ligne(sortie,salle.salle(),salle.capacite(),salle.vendues(),montant(salle.taux()));
            sortie.newLine();
            ligne(sortie,"Film","Salle","Date/heure","Capacité","Billets","Occupation (%)");
            for (var seance:s.parSeance()) ligne(sortie,seance.film(),seance.salle(),seance.dateHeure(),
                    seance.capacite(),seance.vendues(),montant(seance.taux()));
        }
    }

    private void verifierAcces(Compte c) throws ValidationException {
        if (c==null || (!c.estAdministrateur() && !"manager".equalsIgnoreCase(c.getRole())))
            throw new ValidationException("Accès aux statistiques réservé aux administrateurs et managers.");
    }

    private String montant(double valeur) { return String.format(Locale.FRANCE,"%.2f",valeur); }

    private void ligne(BufferedWriter writer,Object... cellules) throws IOException {
        for (int i=0;i<cellules.length;i++) {
            if (i>0) writer.write(';');
            String valeur=cellules[i]==null ? "" : cellules[i].toString();
            if (cellules[i] instanceof String && !valeur.isBlank()
                    && "=+-@".indexOf(valeur.stripLeading().charAt(0))>=0) valeur="'"+valeur;
            writer.write("\"" + valeur.replace("\"","\"\"") + "\"");
        }
        writer.newLine();
    }
}
