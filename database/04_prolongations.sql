-- Sélectionner la base PlayPass dans phpMyAdmin avant l'import.
CREATE TABLE IF NOT EXISTS decisions_partie (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  partie_id BIGINT NOT NULL,
  source_id BIGINT NOT NULL,
  destination_id BIGINT NOT NULL,
  type VARCHAR(32) NOT NULL,
  decide_le DATETIME(6) NOT NULL,
  fin_initiale DATETIME(6) NOT NULL,
  minutes_demandees INT,
  debut DATETIME(6),
  fin DATETIME(6),
  traite_le DATETIME(6),
  CONSTRAINT fk_decision_partie FOREIGN KEY (partie_id) REFERENCES parties(id) ON DELETE RESTRICT,
  CONSTRAINT fk_decision_source FOREIGN KEY (source_id) REFERENCES postes(id) ON DELETE RESTRICT,
  CONSTRAINT fk_decision_destination FOREIGN KEY (destination_id) REFERENCES postes(id) ON DELETE RESTRICT,
  CHECK (BINARY type IN ('REPORTER','TERMINER','PROLONGER','TRANSFERT_PREVU','TRANSFERT_EFFECTUE','TRANSFERT_ANNULE')),
  CHECK ((type IN ('REPORTER','TERMINER') AND debut IS NULL AND fin IS NULL AND minutes_demandees IS NULL)
      OR (type NOT IN ('REPORTER','TERMINER') AND debut IS NOT NULL AND fin IS NOT NULL AND fin > debut
          AND minutes_demandees IS NOT NULL AND minutes_demandees > 0)),
  CHECK ((type IN ('TRANSFERT_EFFECTUE','TRANSFERT_ANNULE')) = (traite_le IS NOT NULL)),
  INDEX ix_decision_partie (partie_id,id),
  INDEX ix_transfert_creneau (destination_id,type,fin,debut)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
