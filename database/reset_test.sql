-- PlayPass / MariaDB 10.4+. Sauvegarder et tester la restauration avant chaque utilisation.
-- Arrêter le backend et tout autre client qui écrit. Utiliser une nouvelle connexion.
-- Depuis la racine du projet, dans le client mysql connecté à playpass_db :
--   SOURCE database/reset_test.sql
-- Sans confirmation, les changements sont simulés puis annulés.
-- Pour valider, exécuter ces deux lignes dans une même session après la simulation :
--   SET @confirmer_reset_playpass = 'REINITIALISER playpass_db';
--   SOURCE database/reset_test.sql
-- Ne pas utiliser --force. Après COMMIT, le retour à l'état initial nécessite la sauvegarde.

DELIMITER //
BEGIN NOT ATOMIC
    DECLARE valider BOOLEAN DEFAULT FALSE;
    DECLARE transaction_ouverte BOOLEAN DEFAULT FALSE;
    DECLARE nb_postes BIGINT DEFAULT 0;
    DECLARE empreinte_avant CHAR(64);
    DECLARE empreinte CHAR(64);
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        IF transaction_ouverte THEN
            ROLLBACK;
        END IF;
        RESIGNAL;
    END;

    SET valider = BINARY @confirmer_reset_playpass = BINARY 'REINITIALISER playpass_db';
    SET @confirmer_reset_playpass = NULL;
    IF DATABASE() IS NULL OR BINARY DATABASE() <> BINARY 'playpass_db'
       OR @@foreign_key_checks <> 1 OR @@in_transaction <> 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Sélectionnez playpass_db dans une session neuve avec les clés étrangères actives.';
    END IF;

    SET TRANSACTION ISOLATION LEVEL SERIALIZABLE;
    START TRANSACTION;
    SET transaction_ouverte = TRUE;
    IF (SELECT COUNT(*) FROM information_schema.tables
        WHERE table_schema = DATABASE() AND engine = 'InnoDB'
          AND table_name IN ('postes','reglements','decisions_partie','parties','reservations')) <> 5
       OR EXISTS (SELECT 1 FROM information_schema.triggers WHERE trigger_schema = DATABASE())
       OR EXISTS (SELECT 1 FROM information_schema.referential_constraints
                  WHERE unique_constraint_schema = DATABASE()
                    AND delete_rule IN ('CASCADE','SET NULL')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Schéma à vérifier avant réinitialisation.';
    END IF;

    SELECT COUNT(*) INTO nb_postes FROM postes FOR UPDATE;
    SELECT nb_postes AS postes_avant,
           (SELECT COUNT(*) FROM reglements) AS reglements_avant,
           (SELECT COUNT(*) FROM decisions_partie) AS decisions_avant,
           (SELECT COUNT(*) FROM parties) AS parties_avant,
           (SELECT COUNT(*) FROM reservations) AS reservations_avant;

    -- Empreinte ordonnée de toutes les caractéristiques à conserver.
    FOR passage IN 1..2 DO
        SET empreinte = SHA2('', 256);
        FOR p IN (SELECT id, nom, type, tarif_horaire, nombre_manettes, description, date_creation
                  FROM postes ORDER BY id) DO
            SET empreinte = SHA2(CONCAT(empreinte, JSON_ARRAY(p.id, p.nom, p.type,
                p.tarif_horaire, p.nombre_manettes, p.description, p.date_creation)), 256);
        END FOR;
        IF passage = 1 THEN
            SET empreinte_avant = empreinte;
            -- Les règlements et les décisions dépendent des parties, qui référencent les réservations.
            DELETE FROM reglements;
            DELETE FROM decisions_partie;
            DELETE FROM parties;
            DELETE FROM reservations;
            UPDATE postes SET etat_technique = 'EN_SERVICE' WHERE etat_technique <> 'EN_SERVICE';
        END IF;
    END FOR;

    IF NOT (empreinte_avant <=> empreinte) OR empreinte IS NULL
       OR (SELECT COUNT(*) FROM postes) <> nb_postes
       OR EXISTS (SELECT 1 FROM postes WHERE etat_technique <> 'EN_SERVICE')
       OR EXISTS (SELECT 1 FROM reglements) OR EXISTS (SELECT 1 FROM decisions_partie)
       OR EXISTS (SELECT 1 FROM parties) OR EXISTS (SELECT 1 FROM reservations) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Contrôle final en échec, réinitialisation annulée.';
    END IF;

    SELECT nb_postes AS postes_en_service, empreinte AS empreinte_postes,
           (SELECT COUNT(*) FROM reglements) AS reglements,
           (SELECT COUNT(*) FROM decisions_partie) AS decisions,
           (SELECT COUNT(*) FROM parties) AS parties,
           (SELECT COUNT(*) FROM reservations) AS reservations,
           (SELECT COALESCE(SUM(montant),0) FROM reglements) AS recettes;
    IF valider THEN
        COMMIT;
        SELECT 'COMMIT' AS resultat;
    ELSE
        ROLLBACK;
        SELECT 'SIMULATION - ROLLBACK' AS resultat;
    END IF;
END//
DELIMITER ;
