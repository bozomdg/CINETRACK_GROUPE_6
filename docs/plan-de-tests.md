# Plan de tests CineTrack

| Domaine | Action | Résultat attendu |
| --- | --- | --- |
| Installation | Appliquer les deux migrations deux fois sur le jeu de test | Comptes, réservations et compteurs conservés ; numéros de billets uniques |
| Planning | Même salle avec chevauchement, dont un créneau qui passe minuit | Enregistrement refusé à l'ajout et à la modification |
| Planning | Créneaux contigus, autre salle, réutilisation après suppression logique | Créneaux autorisés |
| Planning | Dépasser la capacité ou déplacer une séance déjà réservée | Message explicite, aucune modification |
| Recherche | Combiner date + salle + film ; titre + genre ; nom + capacité | Seules les lignes satisfaisant tous les critères restent |
| Billetterie | Réserver deux sièges Étudiant puis réserver un siège déjà pris | Deux billets à 250 Rs ; doublon refusé sans perdre une place |
| Annulation | Annuler deux fois la même réservation | Historique conservé, places rendues une seule fois |
| Sécurité | Connexion correcte après un échec puis trois échecs consécutifs | Compteur réinitialisé dans le premier cas ; compte bloqué dans le second |
| Rôles | Essayer la suppression film/salle en caissier et le déblocage d'un collègue | Refus ; suppression et déblocage administrateur journalisés |
| Statistiques | Limiter à une journée, changer un tarif après coup, exporter | Cohérence des ventes et de l'occupation, prix historique et CSV vérifiables |
| Avis | Enregistrer un avis sur une réservation confirmée d'une séance terminée, puis refaire la saisie | Moyenne visible dans Films ; second avis refusé |

Le [scénario JavaFX et PostgreSQL](../tests/integration/AuditCineTrack.java) initialise une base de test vide et refuse tout nom qui ne correspond pas à `ct_audit_<14 caractères hexadécimaux>`. Il vérifie les règles et ouvre des fenêtres JavaFX. Le compte et les réservations éventuellement modifiés par le scénario n'existent que dans cette base de test.
