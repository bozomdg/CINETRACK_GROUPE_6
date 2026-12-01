package modele;

import java.math.BigDecimal;

/** Catégorie et montant tels qu'ils sont configurés dans PostgreSQL. */
public record Tarif(String categorie, BigDecimal prix) {}
