package connexion;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseConnection {
    public static Connection getConnection() throws SQLException {
        Properties config = new Properties();
        Path fichier = Path.of(".cinetrack-local.properties");
        if (Files.isRegularFile(fichier)) {
            try (var lecteur = Files.newBufferedReader(fichier, StandardCharsets.UTF_8)) {
                config.load(lecteur);
            } catch (IOException e) {
                throw new SQLException("Configuration PostgreSQL locale illisible.", "08001", e);
            }
        }
        String url = valeur("CINETRACK_DB_URL",config.getProperty("url","jdbc:postgresql://localhost:5432/cinetrack"));
        String user = valeur("CINETRACK_DB_USER",config.getProperty("user","postgres"));
        String motDePasse = valeur("CINETRACK_DB_PASSWORD",config.getProperty("password"));
        if (motDePasse == null || motDePasse.isBlank())
            throw new SQLException("Mot de passe PostgreSQL non configuré. Consultez le README.", "08001");
        return DriverManager.getConnection(url,user,motDePasse);
    }

    private static String valeur(String nom, String valeurParDefaut) {
        String valeur = System.getenv(nom);
        return valeur == null || valeur.isBlank() ? valeurParDefaut : valeur;
    }
}
