-- Sélectionner la base PlayPass dans phpMyAdmin avant l'import.
CREATE TABLE IF NOT EXISTS parties (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  poste_id BIGINT NOT NULL,
  reservation_id BIGINT NULL UNIQUE,
  activite VARCHAR(16) NOT NULL,
  debut_reel DATETIME(6) NOT NULL,
  fin_prevue DATETIME(6) NOT NULL,
  fin_reelle DATETIME(6),
  nombre_joueurs INT NOT NULL,
  tarif_horaire DECIMAL(10,2) NOT NULL,
  statut VARCHAR(16) NOT NULL,
  -- Les NULL sont multiples dans un index unique. Seule une partie active retient le poste.
  poste_actif BIGINT GENERATED ALWAYS AS (IF(statut='EN_COURS',poste_id,NULL)) VIRTUAL,
  UNIQUE KEY uq_partie_active (poste_actif),
  CONSTRAINT fk_partie_poste FOREIGN KEY (poste_id) REFERENCES postes(id) ON DELETE RESTRICT,
  CONSTRAINT fk_partie_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE RESTRICT,
  CHECK (nombre_joueurs > 0 AND tarif_horaire > 0),
  CHECK (fin_prevue > debut_reel),
  CHECK (BINARY activite IN ('BILLARD','BABY_FOOT','PS5')),
  CHECK ((BINARY statut='EN_COURS' AND fin_reelle IS NULL) OR
         (BINARY statut='TERMINEE' AND fin_reelle IS NOT NULL AND fin_reelle >= debut_reel)),
  INDEX ix_partie_poste (poste_id,statut),
  INDEX ix_partie_statut (statut,debut_reel)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
