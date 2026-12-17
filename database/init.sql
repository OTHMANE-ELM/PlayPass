CREATE DATABASE IF NOT EXISTS playpass_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE playpass_db;
CREATE TABLE IF NOT EXISTS postes (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(100) NOT NULL UNIQUE,
  type VARCHAR(16) NOT NULL,
  tarif_horaire DECIMAL(10,2) NOT NULL,
  etat_technique VARCHAR(16) NOT NULL DEFAULT 'EN_SERVICE',
  nombre_manettes INT NULL,
  description VARCHAR(1000),
  date_creation DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  date_modification DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  CHECK (CHAR_LENGTH(TRIM(nom)) > 0 AND nom NOT REGEXP '(^[[:space:]]|[[:space:]]$|[[:space:]]{2})'),
  CHECK (tarif_horaire > 0),
  CHECK (BINARY etat_technique IN ('EN_SERVICE','HORS_SERVICE')),
  CHECK ((BINARY type = 'PS5' AND nombre_manettes IS NOT NULL AND nombre_manettes >= 1)
      OR (BINARY type IN ('BABY_FOOT','BILLARD') AND nombre_manettes IS NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
