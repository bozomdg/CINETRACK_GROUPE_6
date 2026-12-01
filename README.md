# CineTrack V2

Backoffice JavaFX / PostgreSQL du Cinéma Le Lumière. Le point d'entrée Maven est `main.Main`. Ouvrir le projet depuis son dossier racine avec un JDK 21 ou ultérieur.

## Mettre à jour sans perdre la base

1. Fermer CineTrack. Dans pgAdmin, sauvegarder la base CineTrack utilisée par l'application (**Backup**). Pour une première installation seulement, créer une base vide et exécuter [le script initial](src/sql/cinetrack%201.sql).
2. Dans le **Query Tool** de cette base, exécuter les migrations dans l'ordre : [001 — billetterie et comptes](src/sql/migrations/001-billetterie-et-comptes.sql), puis [002 — tarifs complémentaires](src/sql/migrations/002-tarifs-complementaires.sql). Utiliser le même schéma que l'application (habituellement `public`).
3. Lancer avec `mvn clean javafx:run`. Le même mot de passe d'application reste valable. La nouvelle version et l'ancien code de réservation ne doivent pas écrire dans la même base : maintenant, le trigger gère le compteur de places.

La connexion prend `CINETRACK_DB_URL`, `CINETRACK_DB_USER` et `CINETRACK_DB_PASSWORD` depuis l'environnement. Il est aussi possible de créer `.cinetrack-local.properties` à la racine (ignoré par Git) avec `url`, `user` et `password`. Le mot de passe PostgreSQL est distinct du compte utilisé dans CineTrack. Si un vrai mot de passe a déjà été commité, le renouveler et prévenir le groupe sans le republier dans Git.

## Vérifier à l'écran

- **Admin → Séances.** Planifier la même salle à 14 h et 15 h avec un film de 90 minutes : la deuxième séance doit être refusée. À 15 h 30, elle doit passer. Vérifier aussi la capacité et les filtres date, salle et film.
- **Caissier → Clients, puis Séances.** Créer une fiche et la sélectionner dans une réservation. Sélectionner deux sièges, choisir le tarif Étudiant et vérifier le total avant de confirmer. Dans **Voir les réservations**, voir les identifiants des billets, puis annuler et vérifier le retour des places.
- **Admin → Gestionnaires.** Créer un compte de test. Après trois échecs consécutifs ce compte ne peut plus ouvrir de session jusqu'au déblocage. L'administrateur le sélectionne et utilise **Débloquer le compte**. Si le seul compte administrateur est bloqué, un responsable autorisé peut le rétablir dans pgAdmin en remettant `bloque=false` et `tentatives_echouees=0` pour ce compte précis.
- **Admin ou manager → Statistiques.** Afficher une date connue, vérifier les totaux et exporter le tableau en CSV. La période utilise la date de projection. Un avis saisi par le caissier à partir d'une réservation confirmée et terminée met à jour la moyenne affichée dans Films.

Les prix de démonstration déjà saisis sont conservés. Les tarifs Réduit (250 Rs) et Abonnement (200 Rs) ajoutés par la migration sont modifiables en PostgreSQL. À la migration, les anciennes réservations reprennent le prix connu à cet instant et obtiennent des numéros de billets sans changer les places restantes. Les nouveaux achats conservent leur prix unitaire même si le tarif change ensuite. Les billets d'une réservation annulée restent visibles dans l'historique avec le statut annulé.

## Tests

`mvn clean verify` exécute les tests JUnit. Le [plan de tests](docs/plan-de-tests.md) décrit les scénarios métier. Les tests qui écrivent des données doivent être exécutés sur une base PostgreSQL jetable, jamais sur les données de groupe.
