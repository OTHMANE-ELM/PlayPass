USE playpass_db;
INSERT INTO postes (nom, type, tarif_horaire, etat_technique, nombre_manettes) VALUES
('Billard 01', 'BILLARD', 40, 'EN_SERVICE', NULL),
('Billard 02', 'BILLARD', 40, 'EN_SERVICE', NULL),
('Billard 03', 'BILLARD', 40, 'EN_SERVICE', NULL),
('Billard 04', 'BILLARD', 40, 'HORS_SERVICE', NULL),
('Baby-foot 01', 'BABY_FOOT', 20, 'EN_SERVICE', NULL),
('Baby-foot 02', 'BABY_FOOT', 20, 'EN_SERVICE', NULL),
('Baby-foot 03', 'BABY_FOOT', 20, 'EN_SERVICE', NULL),
('PS5 01', 'PS5', 30, 'EN_SERVICE', 4),
('PS5 02', 'PS5', 30, 'EN_SERVICE', 2),
('PS5 03', 'PS5', 30, 'HORS_SERVICE', 4)
ON DUPLICATE KEY UPDATE id = id;
