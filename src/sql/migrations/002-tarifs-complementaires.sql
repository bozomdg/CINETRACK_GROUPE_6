-- Complète la grille de démonstration sans modifier les prix déjà configurés.
BEGIN;
ALTER TYPE categorie_tarif ADD VALUE IF NOT EXISTS 'REDUIT';
ALTER TYPE categorie_tarif ADD VALUE IF NOT EXISTS 'ABONNEMENT';
COMMIT;
BEGIN;
INSERT INTO tarif(prix,categorie) VALUES (250.00,'REDUIT'),(200.00,'ABONNEMENT')
ON CONFLICT(categorie) DO NOTHING;
COMMIT;
