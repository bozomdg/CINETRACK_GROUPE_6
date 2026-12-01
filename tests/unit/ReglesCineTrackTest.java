import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import exception.ValidationException;
import modele.Compte;
import modele.Tarif;
import service.FilmService;
import service.SalleService;
import service.SeanceService;

class ReglesCineTrackTest {
    @Test void totalTarifEstExactAuCentime() throws Exception {
        var tarif = new Tarif("REDUIT", new BigDecimal("210.50"));
        assertEquals(new BigDecimal("631.50"), new SeanceService().calculerTotal(tarif, 3));
    }

    @Test void refuseUneQuantiteInvalideOuUnTarifAbsent() {
        var service = new SeanceService();
        var tarif = new Tarif("NORMAL", new BigDecimal("350.00"));
        assertThrows(ValidationException.class, () -> service.calculerTotal(tarif, 0));
        assertThrows(ValidationException.class, () -> service.calculerTotal(null, 1));
    }

    @Test void unCaissierNePeutPasSupprimerUnFilmOuUneSalle() {
        var caissier = new Compte(3,"test","","caissier");
        assertThrows(ValidationException.class, () -> new FilmService().supprimerFilm(caissier, 1));
        assertThrows(ValidationException.class, () -> new SalleService().supprimerSalle(caissier, 1));
    }

    @Test void valideLesDatesAvantInterrogationPostgreSql() {
        assertThrows(ValidationException.class, () -> new SeanceService().rechercherSeances("2026-02-30", null, null));
    }
}
