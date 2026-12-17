-- Sélectionner la base PlayPass avant l’import. Réexécutable sans recréer les montants figés.
ALTER TABLE parties ADD COLUMN IF NOT EXISTS montant DECIMAL(20,2) NULL;

CREATE TABLE IF NOT EXISTS reglements (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  partie_id BIGINT NOT NULL,
  montant DECIMAL(20,2) NOT NULL,
  mode_paiement VARCHAR(20) NOT NULL,
  date_paiement DATETIME(6) NOT NULL,
  reference VARCHAR(40) NOT NULL,
  CONSTRAINT uq_reglement_partie UNIQUE (partie_id),
  CONSTRAINT uq_reglement_reference UNIQUE (reference),
  CONSTRAINT fk_reglement_partie FOREIGN KEY (partie_id) REFERENCES parties(id) ON DELETE RESTRICT,
  CHECK (montant >= 0),
  CHECK (BINARY mode_paiement IN ('ESPECES','CARTE_BANCAIRE')),
  INDEX ix_paiement_date (date_paiement)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Secondes entières, puis arrondi HALF_UP en centimes sans division flottante.
UPDATE parties
SET montant = ((tarif_horaire * 100 * TIMESTAMPDIFF(SECOND, debut_reel, fin_reelle) + 1800) DIV 3600) * 0.01
WHERE statut='TERMINEE' AND montant IS NULL AND tarif_horaire > 0
  AND debut_reel IS NOT NULL AND fin_reelle >= debut_reel;

-- Ces parties restent à vérifier manuellement. Aucun règlement n’est créé.
SELECT id AS partie_a_verifier, poste_id, debut_reel, fin_reelle, tarif_horaire
FROM parties WHERE statut='TERMINEE' AND montant IS NULL;
