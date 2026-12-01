-- À exécuter sur la base CineTrack existante, dans le schéma utilisé par l'application.
-- Les réservations et les clients existants sont conservés.
BEGIN;
SET LOCAL lock_timeout = '5s';

-- Les anciennes bases peuvent ne pas avoir reçu l'ajout de la suppression logique et du plan.
ALTER TABLE film ADD COLUMN IF NOT EXISTS is_deleted boolean NOT NULL DEFAULT false;
ALTER TABLE salle ADD COLUMN IF NOT EXISTS is_deleted boolean NOT NULL DEFAULT false;
ALTER TABLE seance ADD COLUMN IF NOT EXISTS is_deleted boolean NOT NULL DEFAULT false;
ALTER TABLE utilisateur ADD COLUMN IF NOT EXISTS is_deleted boolean NOT NULL DEFAULT false;
CREATE TABLE IF NOT EXISTS place_reservee (
    id_place serial PRIMARY KEY,
    numero_place varchar(10) NOT NULL,
    id_seance integer NOT NULL REFERENCES seance(id_seance) ON DELETE CASCADE,
    id_reservation integer NOT NULL REFERENCES reservation(id_reservation) ON DELETE CASCADE,
    CONSTRAINT uq_place_seance UNIQUE (id_seance, numero_place)
);

ALTER TABLE seance DROP CONSTRAINT IF EXISTS uq_salle_horaire;
CREATE UNIQUE INDEX IF NOT EXISTS uq_seance_active_horaire
    ON seance (id_salle, date_seance, heure_debut) WHERE NOT is_deleted;

ALTER TABLE utilisateur ADD COLUMN IF NOT EXISTS tentatives_echouees integer NOT NULL DEFAULT 0;
ALTER TABLE utilisateur ADD COLUMN IF NOT EXISTS bloque boolean NOT NULL DEFAULT false;

ALTER TABLE reservation ADD COLUMN IF NOT EXISTS prix_unitaire numeric(8,2);
-- Le prix historique n'était pas stocké : reprendre le prix connu à la migration.
UPDATE reservation r SET prix_unitaire=t.prix FROM tarif t
WHERE r.id_tarif=t.id_tarif AND r.prix_unitaire IS NULL;
ALTER TABLE reservation ALTER COLUMN prix_unitaire SET NOT NULL;

CREATE TABLE IF NOT EXISTS billet (
    id_billet bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_reservation integer NOT NULL REFERENCES reservation(id_reservation) ON DELETE CASCADE,
    rang integer NOT NULL CHECK (rang > 0),
    UNIQUE (id_reservation, rang)
);
INSERT INTO billet (id_reservation, rang)
SELECT r.id_reservation, n FROM reservation r
CROSS JOIN LATERAL generate_series(1, r.nb_place) AS g(n)
WHERE r.statut='CONFIRMEE' ON CONFLICT (id_reservation, rang) DO NOTHING;

CREATE OR REPLACE FUNCTION ct_prix_reservation() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    SELECT prix INTO STRICT NEW.prix_unitaire FROM tarif WHERE id_tarif=NEW.id_tarif;
    RETURN NEW;
END $$;

CREATE OR REPLACE FUNCTION ct_places_et_billets() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        IF NEW.statut IN ('EN_ATTENTE','CONFIRMEE') THEN
            UPDATE seance SET place_dispo=place_dispo-NEW.nb_place
              WHERE id_seance=NEW.id_seance AND NOT is_deleted AND place_dispo>=NEW.nb_place;
            IF NOT FOUND THEN
                RAISE EXCEPTION USING ERRCODE='P0001', MESSAGE='Séance indisponible ou nombre de places insuffisant.';
            END IF;
        END IF;
    ELSIF OLD.statut IN ('EN_ATTENTE','CONFIRMEE') AND NEW.statut='ANNULEE' THEN
        UPDATE seance SET place_dispo=place_dispo+OLD.nb_place WHERE id_seance=OLD.id_seance;
        DELETE FROM place_reservee WHERE id_reservation=OLD.id_reservation;
    ELSIF OLD.statut='ANNULEE' AND NEW.statut<>'ANNULEE' THEN
        RAISE EXCEPTION 'Une réservation annulée ne peut pas être réactivée.';
    END IF;

    IF NEW.statut='CONFIRMEE' THEN
        INSERT INTO billet (id_reservation,rang)
            SELECT NEW.id_reservation, n FROM generate_series(1, NEW.nb_place) AS g(n)
            ON CONFLICT (id_reservation,rang) DO NOTHING;
    END IF;
    RETURN NULL;
END $$;

DROP TRIGGER IF EXISTS ct_prix_reservation ON reservation;
CREATE TRIGGER ct_prix_reservation BEFORE INSERT ON reservation
    FOR EACH ROW EXECUTE FUNCTION ct_prix_reservation();
DROP TRIGGER IF EXISTS ct_places_et_billets ON reservation;
CREATE TRIGGER ct_places_et_billets AFTER INSERT OR UPDATE OF statut ON reservation
    FOR EACH ROW EXECUTE FUNCTION ct_places_et_billets();

CREATE OR REPLACE PROCEDURE ct_annuler_reservation(p_reservation integer, p_acteur integer)
LANGUAGE plpgsql AS $$
BEGIN
    UPDATE reservation SET statut='ANNULEE'
        WHERE id_reservation=p_reservation AND statut IN ('EN_ATTENTE','CONFIRMEE');
    IF NOT FOUND THEN RAISE EXCEPTION 'Réservation introuvable ou déjà annulée.'; END IF;
    IF p_acteur IS NOT NULL THEN
        INSERT INTO log(action,id_user) VALUES ('Annulation de la réservation #' || p_reservation,p_acteur);
    END IF;
END $$;

CREATE TABLE IF NOT EXISTS avis_film (
    id_reservation integer PRIMARY KEY REFERENCES reservation(id_reservation) ON DELETE RESTRICT,
    note smallint NOT NULL CHECK (note BETWEEN 1 AND 5),
    commentaire varchar(500) NOT NULL,
    date_avis timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP
);
COMMIT;
