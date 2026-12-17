# Suivi de PlayPass

Dernière vérification locale le 17 décembre 2026. Une case cochée indique une fonctionnalité mise en œuvre et vérifiée. Les sept parties sont implémentées. Les résultats consolidés figurent en section 7.

## 1. Initialisation et gestion des postes

- [x] Maven Wrapper Windows, Java 21, Spring Boot, React et Vite
- [x] Schéma utf8mb4 MariaDB et import manuel des dix postes sans doublons
- [x] API CRUD, état technique, validation, recherche, filtres, compteurs et santé
- [x] Swagger UI et document OpenAPI
- [x] Tableau de bord et gestion des postes en français, affichage MAD et menu mobile
- [x] Formulaire, changement de type, modification, changement d’état et confirmation de suppression
- [x] Notifications, détection des erreurs réseau et relance
- [x] Persistance après redémarrage du backend

**Reste à faire** — Aucun blocage identifié pour le périmètre local. Le lanceur Linux est fourni, son exécution sous Linux reste non vérifiée.

**Fichiers importants** — `backend/pom.xml`, `application.properties`, `PosteService.java`, `PosteApiTest.java`, `database/*.sql`, `frontend/src/pages/`, `PosteModal.jsx`, `posteService.js`, `README.md` et `docs/`.

**Tests réalisés**

- Maven clean test puis clean package avec 19 cas JUnit/MockMvc réussis sur H2 pour chaque exécution. Les transactions de test sont annulées.
- Exécution de spring-boot:run avec MariaDB 10.4.32. Deux imports SQL, dix postes distincts, huit libres, deux hors service. Contrôle HTTP de la santé, du détail, des filtres combinés, des erreurs 400 et 404, des compteurs et de la documentation.
- npm install, lint et build réussis. Serveur Vite lancé avec npm run dev.
- Chrome avec Playwright en local. Recherche et filtres, validation du nom et des manettes, création d’une PS5 temporaire, conversion en billard à 47,25 MAD, mise hors service puis remise en service. Relecture après redémarrage, annulation puis confirmation de la suppression et retour aux dix postes. Aucune erreur de console sur le parcours normal.
- Vérification du tableau de bord entre 320 et 1 366 pixels, navigation mobile et ouverture du formulaire. Panne réseau simulée séparément, erreur réseau attendue et retour des données après Réessayer. Huit opérations visibles dans Swagger UI.

**Problèmes et solutions** — Le système utilisait Java 24 sans JAVA_HOME ni Maven global. Le terminal du projet utilise le JDK 21 déjà installé et le Wrapper généré à partir du cache Maven. L’import de police initial a été corrigé en utilisant index.css. Le test navigateur attend maintenant que les compteurs soient affichés avant de les lire.

**Prochaine étape** — Définir les règles de réservation avec le gérant avant d’étendre le schéma.

## 2. Gestion des réservations

- [x] Migration non destructive, relation Reservation → Poste et historique sans suppression en cascade.
- [x] Création en attente ou confirmée, consultation, modification et réaffectation.
- [x] Confirmation, annulation horodatée et lecture seule des réservations annulées ou passées.
- [x] Horloge injectable de Casablanca, durées personnalisées, journées et passages de minuit.
- [x] Disponibilités, motifs, règles PS5, détection des chevauchements et contrôle des bornes.
- [x] Verrouillage des postes et des réservations, protection des modifications techniques et gestion des versions.
- [x] Huit nouvelles opérations REST documentées, filtres combinables et statistiques journalières.
- [x] Navigation, formulaire, récapitulatif, détails, confirmation d’annulation et recherche sur mobile et ordinateur.
- [x] Tableau de bord, cinq prochaines confirmations au maximum, badges dynamiques et actualisation périodique.
- [x] Persistance après redémarrage et essais concurrents sur MariaDB isolée.

### Fichiers créés

- Base de données — `database/02_reservations.sql`.
- Backend — `config/TempsConfig.java`, `entity/Reservation.java`, `enums/StatutReservation.java`, `repository/ReservationRepository.java`, `service/DisponibiliteService.java`, `service/ReservationService.java`, `mapper/ReservationMapper.java`, `controller/ReservationController.java`.
- DTO — `ReservationRequest.java`, `ReservationResponse.java`, `ReservationStatistiquesResponse.java`, `DisponibiliteResponse.java`.
- Tests — `ReservationApiTest.java`, `ReservationMariaDbIT.java`, `ReservationPersistanceIT.java`.
- React — `pages/Reservations.jsx`, `components/common/Indicateurs.jsx`, `components/reservations/ReservationModal.jsx`, `ReservationDetailsModal.jsx`, `ReservationTable.jsx`, `services/reservationService.js`, `utils/reservations.js` et `reservations.css`.

### Fichiers modifiés

- Backend — `WebConfig.java`, `Statistiques.java`, `ApiErrors.java`, `PosteMapper.java`, `PosteRepository.java`, `PosteService.java`.
- React — `App.jsx`, `main.jsx`, `components/common/Activite.jsx`, `components/layout/Layout.jsx`, `hooks/useSalle.js`, `pages/Dashboard.jsx`, `pages/Postes.jsx`.
- Documentation — `README.md`, `docs/API.md`, `docs/ARCHITECTURE.md`, `SUIVI_AVANCEMENT.md`. Dépendances et versions conservées.

### Vérifications du 16 décembre 2026

**69 tests JUnit distincts réussis, aucun échec, aucune erreur, aucun test ignoré.**

| Suite | Cas réussis | Base |
| --- | ---: | --- |
| PosteApiTest | 19 | H2 |
| ReservationApiTest | 47 | H2 avec horloge contrôlée |
| ReservationMariaDbIT | 2 | MariaDB 10.4.32 dédiée |
| ReservationPersistanceIT | 1 | MariaDB 10.4.32 dédiée |

- `clean test` et `clean package` ont chacun exécuté les 66 cas ordinaires. Les trois cas MariaDB ont été lancés explicitement avec la commande du README. Le serveur a redémarré avec `spring-boot:run`. Vite déjà actif a été réutilisé. Lint et compilation de production réussis.
- Deux transactions synchronisées utilisant deux connexions MariaDB distinctes ont tenté de créer directement puis, dans un autre test, de confirmer deux demandes en attente. Dans chaque cas, une réussite, un conflit métier 409 et une seule confirmation en base. Le test de persistance a fermé et rouvert le contexte Spring et le pool JDBC.
- Scénario HTTP du 19 décembre 2026 sur la base isolée. Amine accepté à 18 h, Sara refusée à 18 h 30, Yassine accepté à 19 h. Après annulation d’Amine, Sara acceptée à 18 h. PS5 02 refusée pour quatre joueurs et Billard 04 refusé hors service. Contrôle SQL et Chrome des résultats.
- Playwright avec Chrome sur le serveur de test. Consultation, demande PS5 de 37 minutes, modification, confirmation, recherche téléphonique, navigation depuis le tableau de bord, annulation et créneau libéré. Contrôles de largeur de 320 à 1 366 pixels et captures à 390 et 1 440 pixels. Relecture après redémarrage du processus Java. Le test de conflit volontaire a reçu le 409 attendu, conservé le formulaire et permis une nouvelle sélection. Une confirmation devenue active puis annulée a modifié les badges sans rechargement manuel.
- Contrôle final en lecture sur la base habituelle. Navigation entre les trois pages, vérification des disponibilités et des 16 opérations Swagger. Aucune erreur de console en parcours normal.

### Problèmes, solutions et limites

- L’isolation MariaDB par défaut est REPEATABLE-READ. Les écritures utilisent READ_COMMITTED et un verrou pessimiste avant de relire les conflits. Les réaffectations verrouillent les deux postes dans l’ordre croissant.
- Une première heure d’essai fournie par le processus Node différait de l’heure marocaine du navigateur et du serveur. L’essai d’activation a été rejoué avec l’heure de Casablanca de Chrome et a réussi.
- Le premier relevé indiquait 11 postes. À la vérification finale, 10 postes sont présents, dont 3 hors service. L’origine de la différence n’a pas été établie. La somme de contrôle des postes, 4242702307, est identique avant migration, après migration et au contrôle final. Aucune écriture de test sur les postes du gérant. Le contrôle de l’interface compare les cartes aux résultats réels de l’API.
- Les essais MariaDB écrivent uniquement dans `playpass_resa_test_261216`, laissée disponible pour les reproduire. Aucun import de réservation dans `playpass_db`.
- Le rafraîchissement automatique peut prendre environ 15 secondes. L’heure civile stockée ne différencie pas les deux occurrences d’une heure répétée lors d’un changement de décalage. Les tests de concurrence couvrent deux connexions, sans essai de charge massif. Le parcours phpMyAdmin lui-même n’a pas été automatisé, la migration a été exécutée par le client MariaDB de XAMPP.

**Prochaine étape** — En partie 3, définir le démarrage et la fin d’une partie, le lien éventuel avec une confirmation et l’intégration du statut OCCUPE au calcul de disponibilité.

## 3. Gestion des parties

- [x] Migration non destructive, historique et tarif horaire figé au démarrage.
- [x] Démarrage immédiat ou depuis une réservation confirmée pendant son créneau.
- [x] Contrôles des manettes, de l’état technique, des réservations et des parties actives.
- [x] Chronomètre synchronisé sur le serveur, alerte à cinq minutes et signalement du dépassement.
- [x] Clôture manuelle anticipée ou tardive, durée réelle et conservation de la première fin.
- [x] Réservation utilisée protégée, signalement d’une réservation suivante pendant un dépassement.
- [x] Priorité OCCUPE, compteurs, filtre des postes et protections des modifications techniques.
- [x] Page Parties en cours, historique, intégration à la navigation et à la page Réservations.
- [x] Tests de concurrence, tests de régression, lint, build et parcours Chrome.

### Fichiers principaux

- `database/03_parties.sql` ajoute la table et ses contraintes. Les noms de postes et les réservations restent dans les tables existantes.
- Backend — Partie, StatutPartie, PartieRequest, PartieResponse, PartieMapper, PartieRepository, PartieService et PartieController. Intégration dans DisponibiliteService, PosteService, ReservationService, les réponses, le traitement des erreurs et OpenAPI.
- Interface — `pages/Parties.jsx`, `components/parties/PartieModal.jsx`, `services/partieService.js`, `utils/parties.js`, `parties.css`. Routes, navigation, indicateurs, pages Postes, Réservations et tableau de bord adaptés.
- Tests — `PartieApiTest.java` et `PartieMariaDbIT.java`. Consignes et contrats mis à jour dans README et docs.

### Vérifications du 16 décembre 2026

**86 tests JUnit distincts réussis, aucun échec, erreur ou test ignoré.** Les 69 tests des parties 1 et 2 sont conservés. Les exécutions répétées pour le paquet ne sont comptées qu’une fois.

| Suite | Réussites | Environnement |
| --- | ---: | --- |
| PosteApiTest | 19 | H2 |
| ReservationApiTest | 47 | H2 |
| PartieApiTest | 15 | H2 avec horloge contrôlée |
| ReservationMariaDbIT | 2 | MariaDB isolée |
| ReservationPersistanceIT | 1 | MariaDB isolée |
| PartieMariaDbIT | 2 | MariaDB isolée, deux connexions indépendantes |

- Maven Wrapper sous Java 21 — clean test et package réussis avec 81 cas chacun. Les cinq tests MariaDB ont été exécutés séparément. L’application principale a redémarré avec spring-boot:run. Vite a été réutilisé. npm run lint et npm run build réussis.
- Billard 02 à horloge contrôlée — réservation de 18 h à 18 h 30, démarrage à 18 h 05 et fin prévue conservée à 18 h 30. Alerte à 18 h 25, occupation maintenue à 18 h 30, dépassement à 18 h 32. Clôture à 18 h 35 avec 1 800 secondes réellement jouées. Une seconde clôture à 18 h 40 conserve le résultat.
- MariaDB 10.4.32 — deux démarrages en concurrence, puis un démarrage face à une confirmation incompatible. Une seule réussite et un conflit métier 409 dans chaque cas. Vérification des lignes par SQL.
- Chrome avec Playwright sur une instance isolée — démarrage sur réservation et sans réservation, reprise du compteur de 00:05:00 à 00:04:57 après rechargement, alerte, compteur et filtre Occupé, clôture, historique, retour à Réservé après clôture anticipée. Une partie en dépassement a bloqué le démarrage suivant jusqu’à sa clôture. Le refus 409 volontaire a affiché le motif attendu. Parcours ordinaires sans erreur console. Affichages à 1 440, 390 et 375 pixels.
- Application principale en lecture — navigation, fenêtre de nouvelle partie, historique et 21 opérations dans Swagger. Les sommes de contrôle de postes et reservations sont restées à 3147423136 et 3901068784 avant et après migration. Aucune partie d’essai dans playpass_db.

### Choix techniques et limites

Les transactions READ_COMMITTED reprennent le protocole de verrouillage de la partie 2. L’unicité sur la colonne virtuelle poste_actif complète le verrou du poste. Une autre contrainte unique interdit de réutiliser une réservation. Le chronomètre est local entre deux lectures serveur, tandis que les changements provenant d’un autre écran peuvent prendre environ 15 secondes à apparaître.

Les bases de test playpass_resa_test_261216 et playpass_parties_ui_261216 sont distinctes de la base du gérant. Les données de vérification y restent disponibles. La migration a été exécutée avec le client MariaDB de XAMPP. L’import graphique phpMyAdmin et les changements saisonniers d’heure pendant une partie n’ont pas été testés.

## 4. Prolongations intelligentes

- [x] À cinq minutes de la fin, enregistrer un report, maintenir la fin prévue ou prolonger. Conserver la clôture manuelle.
- [x] Calculer le temps sur place et les alternatives compatibles, y compris le nombre de manettes et les parties en dépassement.
- [x] Confirmer sous verrou, protéger le créneau, exécuter ou annuler le transfert et conserver la partie d’origine et son tarif.
- [x] Afficher le récapitulatif, le temps restant et le journal. Recalculer après conflit.

### Vérifications des 16 et 17 décembre 2026

- Maven a exécuté 99 tests sur H2 puis 7 tests d’intégration sur MariaDB isolée, sans échec ni test ignoré. Le paquet Spring Boot, le lint et le build React ont réussi.
- Avec l’horloge de Casablanca fixée à 18 h 25, Billard 02 a obtenu une fin à 18 h 45. Dans un second essai, Billard 01 a été protégé de 18 h 30 à 19 h dès confirmation, puis occupé après transfert. Le statut de la source a été recalculé.
- Cas couverts également en automatisation — durée complète, absence d’alternative, manettes insuffisantes, dépassement, annulation et proposition devenue indisponible.
- Sur `playpass_resa_test_261216`, deux connexions ont mis en concurrence une réservation incompatible avec une prolongation, puis avec un transfert. Chaque essai a donné une réussite et un conflit 409.
- Playwright avec Chrome sur `playpass_extension_test_261216` (largeurs 1440 et 390 px) — report, maintien de la fin, prolongations, journal, rechargement, annulation, transfert tardif, recalcul après 409 et libération par clôture.
- Au redémarrage, contrôle en lecture de l’application principale, de l’historique et des 26 opérations Swagger. Le premier chargement a précédé la disponibilité de l’API. Après démarrage complet, aucune erreur de console.

### Données et limites

Migration `database/04_prolongations.sql` appliquée avec le client MariaDB de XAMPP. Les sommes de contrôle des trois tables existantes étaient identiques immédiatement avant et après migration. À la reprise le 17, les tables postes et parties avaient évolué. La base principale comptait alors dix postes, deux réservations, deux parties terminées et aucune décision. Aucun scénario d’écriture automatisé sur cette base.

L’import graphique phpMyAdmin et la montée en charge n’ont pas été testés. Les autres fenêtres suivent le rafraîchissement périodique de 15 secondes. Un transfert expiré ne protège plus la destination. Il reste dans le journal avec sa fin prévue jusqu’à annulation ou clôture.

## 5. Accueil et suggestions

- [x] Accès depuis le tableau de bord et recherche par activité, joueurs et durée.
- [x] Calcul en lecture seule du premier créneau complet avec horizon configurable, estimation et exclusion des dépassements.
- [x] Activité immédiate pendant l’attente et actions indépendantes dans les formulaires existants.
- [x] Recalcul après conflit, documentation REST et intégration Swagger.

### Implémentation

`SuggestionController`, `SuggestionService`, `SuggestionResponse` et la projection `Blocage` utilisent les réservations et les transferts de la salle. La recherche ne prend aucun verrou d’écriture. Les formulaires de `PartieModal` et `ReservationModal` reçoivent le choix depuis `AccueilGroupe`. Le formulaire de réservation conserve les fractions de seconde de l’heure proposée pour éviter un chevauchement lors de la validation.

### Vérifications du 17 décembre 2026

- Maven a produit le paquet et exécuté 111 tests H2, dont 12 dans `SuggestionTest`. Les 7 tests d’intégration MariaDB sur base dédiée ont également réussi. Lint et build React réussis.
- À 18 h avec l’horloge de Casablanca contrôlée, les 20 minutes libres de Billard 01 ont été écartées. Billard 02 est proposé de 18 h 30 à 19 h 30 et Baby-foot 01 de 18 h à 18 h 20.
- Tests complémentaires de départ immédiat, égalité, fin contiguë, hors service, manettes, horizon, réservations annulées ou en attente, dépassement, prolongation, transfert, conflit de démarrage et conflit de réservation.
- Playwright et Chrome sur `playpass_accueil_261217` avec l’heure réelle du serveur, en 1440 et 390 px. Réservation confirmée sur Billard 02 puis partie démarrée séparément sur Baby-foot 01. Contrôle de l’absence de PS5 compatible, occupation concurrente de la PS5 après suggestion, refus 409 visible et recalcul réussi.
- Application principale en lecture seule après redémarrage du backend. Recherche immédiate, historique et 27 opérations Swagger vérifiés sans erreur de console.

### Choix et limites

L’horizon de 24 heures inclut la fin de l’activité. L’alternative offre le maximum de minutes entières et les égalités sont résolues par identifiant croissant. Les résultats datent de la recherche. Après un délai, le gérant peut recalculer avant de valider. Les essais ont porté sur l’horizon par défaut. Aucune migration ni écriture de test sur `playpass_db`. La somme de contrôle de `parties` a changé entre deux lectures de contrôle (1350297804 puis 2552195146). La cause reste indéterminée. Les sept parties présentes au contrôle final étaient clôturées avant les essais navigateur. Les trois autres sommes sont restées identiques.

## 6. Encaissement et statistiques

- [x] Prix définitif en MAD à la clôture, durée réelle en secondes entières, tarif initial et arrondi HALF_UP.
- [x] Récapitulatif, règlement immédiat ou différé, espèces ou carte enregistrée manuellement.
- [x] Verrou de partie, vérification du reçu, unicité en base et protection contre le double clic.
- [x] Page Encaissement, impayés, historique et sept filtres cumulables. Export CSV UTF-8 pour Excel.
- [x] Recettes de la journée, répartition par activité et par mode, sept jours avec zéros, impayés toutes dates.
- [x] Encaissement depuis l’historique des parties, aperçu financier sous l’état de la salle et maintien des quatre cartes d’activités.

### Fichiers créés et modifiés

Les chemins Java ci-dessous partent de `backend/src/main/java/com/emsi/playpass/`. Les deux tests sont dans le package correspondant sous `backend/src/test/java/`.

| Zone | Créations | Modifications |
|---|---|---|
| Schéma | `database/06_encaissements.sql` | Aucune migration précédente modifiée |
| Modèle | `entity/Reglement.java`, `enums/ModePaiement.java`, `enums/StatutPaiement.java`, `repository/ReglementRepository.java` | `entity/Partie.java` |
| API | `controller/EncaissementController.java`, `dto/ReglementRequest.java`, `dto/EncaissementResponse.java`, `dto/FiltreReglements.java`, `dto/Recettes.java`, `mapper/EncaissementMapper.java` | `dto/PartieResponse.java`, `mapper/PartieMapper.java` |
| Services | `service/TarificationService.java`, `service/EncaissementService.java`, `service/RecettesService.java`, `service/ExportReglements.java` | `service/PartieService.java` |
| Tests | `EncaissementTest.java`, `EncaissementMariaDbIT.java` | Tests précédents conservés |
| React, sous frontend/src | `pages/Encaissement.jsx`, `components/ReglementModal.jsx`, `components/ApercuFinancier.jsx`, `components/GraphiquesRecettes.jsx`, `services/encaissementService.js`, `encaissement.css` | `App.jsx`, `main.jsx`, `components/layout/Layout.jsx`, `components/parties/PartieModal.jsx`, `pages/Parties.jsx`, `pages/Dashboard.jsx` |
| Configuration frontend | Recharts | `frontend/package.json`, `frontend/package-lock.json`, `frontend/vite.config.js` |
| Documentation | — | `README.md`, `docs/API.md`, `docs/ARCHITECTURE.md`, `SUIVI_AVANCEMENT.md` |

### Vérifications du 17 décembre 2026

- Maven Wrapper et JDK 21, package exécutable, 135 tests H2 dont 24 de caisse, 8 tests d’intégration MariaDB dont 1 de caisse. Total de 143 tests sans échec ni test ignoré. Lint et build React réussis.
- À horloge contrôlée de Casablanca, 30 MAD de billard en espèces et 30 MAD de PS5 par carte, puis 10 MAD de baby-foot en attente. Premier bilan de 60 MAD encaissés, 10 MAD dus, deux parties payées et une impayée. Après règlement du baby-foot, 70 MAD encaissés, aucun solde, trois paiements. La deuxième tentative sur le billard renvoie 409 et laisse 70 MAD.
- Tests complémentaires de durée, arrondis, tarif initial, transfert, prolongation, dépassement, seconde clôture, paiement le lendemain, réservations seules, modes invalides, filtres, CSV et données historiques incomplètes.
- Sur `playpass_resa_test_261216`, deux transactions sur deux connexions MariaDB ont produit une réussite et un conflit 409, un seul reçu et une hausse unique de 20 MAD. Le reçu a été relu à l’identique après redémarrage de Spring.
- Sur `playpass_caisse_261217`, deux passages de la migration ont donné les mêmes montants historiques de 24,67, 9,67 et 0,01 MAD, une partie active sans montant et zéro règlement. Playwright avec Chrome a ensuite testé le report, l’encaissement par carte depuis l’historique, le paiement immédiat en espèces, la caisse, les filtres, le téléchargement d’un CSV, les graphiques vides et alimentés, le menu et l’annulation de la confirmation. Largeurs de 1440 et 390 px et contrôle de l’historique à 320 px.
- Sur `playpass_db`, sauvegarde locale avant migration dans `.tmp/avant-caisse-261217.sql` hors Git. Contrôles identiques avant et après sur les postes, réservations, décisions et anciennes colonnes des 15 parties. Les 11 parties terminées ont reçu un montant pour un total de 42,30 MAD. Aucun montant sur les quatre parties actives. Aucun dossier incomplet et aucun paiement créé. Contrôles de la base principale en lecture seule après migration. Playwright a vérifié les 11 impayés, les 11 entrées d’historique, l’état vide des recettes et les 35 opérations Swagger sans erreur de console.

### Incidents et limites

- Le chargement différé de Recharts provoquait un premier rechargement Vite. Le préchargement de la dépendance par Vite et l’ajustement des graphiques au redimensionnement ont corrigé le parcours mobile.
- Une compilation Maven et Vite lancée simultanément a épuisé la mémoire disponible. Les relances séquentielles ont réussi avec des limites de mémoire temporaires et Mockito chargé comme agent de test. Le JDK, le POM et les paramètres MariaDB du projet restent inchangés.
- Import réalisé avec le client MariaDB 10.4.32 de XAMPP. Les interfaces graphiques phpMyAdmin et Excel n’ont pas été testées. Le fichier téléchargé a été contrôlé directement. Les paiements par carte sont déclaratifs. L’historique ne permet pas de déduire un règlement antérieur réalisé hors application. Les montants de durée inférieure à la seconde valent zéro.

## 7. Planning global, tests et finalisation

### Résultat du 17 décembre 2026

- [x] Route /planning et menu actif, grille sur 24 heures, noms et heures fixes, ligne du temps serveur, agenda mobile et filtres.
- [x] GET /api/planning par date, activité et poste. Lecture des données existantes sans migration ni duplication.
- [x] Minuit, créneaux contigus, reliquats, fins réelles, dépassements, conflits visibles, prolongations, destinations protégées et déplacements exécutés.
- [x] Réservation depuis une plage libre, modification, annulation, démarrage, prolongation, transfert, clôture et règlement depuis les détails.
- [x] Relecture après action et toutes les 15 secondes. Reprise après erreur HTTP 503 simulée avec date, recherche et défilement conservés.
- [x] Installation dans une copie sans target ni node_modules, génération d’une base indépendante, lancement du JAR et consultation des 11 postes. Dans cette copie, le transfert d’Omar a été effectué par API à 19 h 20 min 20 s. Le planning a conservé la sortie de PS5 01 et l’entrée sur PS5 02 au même instant, avec les deux secondes de protection précédentes.
- [x] Documentation API, architecture, installation Windows, six diagrammes Mermaid, audit Java et scénario de dix minutes.

### Vérifications exécutées

| Commande ou contrôle | Résultat |
|---|---|
| Maven Wrapper clean test | 154 tests H2 réussis dont 19 nouveaux dans PlanningTest |
| Maven Wrapper clean package | 154 tests rejoués, JAR créé |
| Maven Wrapper -Dtest=*IT test | 8 réussis sur MariaDB dans playpass_resa_test_261216 |
| npm.cmd run lint puis npm.cmd run build | Réussis dans le projet et après npm ci dans la copie |
| Chrome via Playwright | Planning à 1920, 1440, 1366, 1024, 768, 390 et 320 px. 90 minutes mesurées à 216 px. Contrôles mobiles des six pages, sans débordement horizontal de page |
| Serveur relancé | Santé OK, 36 opérations Swagger UI, trois paramètres OpenAPI pour le planning. Tableau de bord à quatre cartes, caisse et planning ouverts en lecture seule sans erreur observée |

**162 tests Maven distincts**, aucun échec, erreur ou test ignoré. Le package rejoue la suite H2. Les parcours Playwright sont comptés à part. Les huit intégrations couvrent les écritures concurrentes de réservation, démarrage, confirmation, prolongation, transfert et paiement ainsi que la persistance après réouverture du contexte et du pool JDBC.

### Parcours isolés

1. Réservation en attente, confirmation, démarrage, 45 minutes jouées, montant de 30 MAD, paiement et recettes. La portion non jouée reste visible.
2. À 18 h 25, fin prévue à 18 h 30 et réservation à 18 h 45. Proposition de 15 min sur place ou de 30 min ailleurs. Confirmation et lecture du planning à horloge contrôlée.
3. Groupe de deux joueurs pour une heure de billard. Jeu de test à horloge contrôlée avec Billard 02 dans 30 min et Baby-foot pendant 20 min. Jeu de soutenance distinct avec Billard 05 à T+30 et Baby-foot 01 libre jusque T+20.
4. Transactions incompatibles sur connexions MariaDB distinctes. Les deux opérations ne peuvent pas occuper simultanément le même poste.
5. Tarification, paiement différé, 60 puis 10 MAD dans le scénario de caisse, total de 70 MAD et refus du double règlement.

Playwright sur serveur isolé a aussi couvert la gestion d’un poste temporaire, les filtres, l’accueil, le cycle de réservation, le transfert prévu puis annulé, la prolongation sur place, la clôture du dépassement, le démarrage de Rania, le règlement manuel, les graphiques et le CSV. Les essais automatisés couvrent les parcours décrits, sans prétendre à toutes les combinaisons de boutons et d’états.

### Fichiers de la partie 7

- Backend ajouté sous com/emsi/playpass — controller/PlanningController.java, service/PlanningService.java, dto/PlanningResponse.java et test PlanningTest.java. Modifiés — repository/PartieRepository.java, repository/DecisionPartieRepository.java et config/WebConfig.java.
- Frontend ajouté sous frontend/src — pages/Planning.jsx, components/PlanningDetails.jsx, services/planningService.js, utils/planning.js et planning.css. Modifiés — App.jsx, components/layout/Layout.jsx et components/reservations/ReservationDetailsModal.jsx.
- Démonstration — database/Soutenance.java et database/soutenance.sql.txt.
- Nouveaux documents — [Installation](docs/GUIDE_INSTALLATION.md), [Soutenance](docs/GUIDE_DEMONSTRATION.md), [Notions Java](docs/NOTIONS_JAVA.md), [Diagrammes](docs/DIAGRAMMES.md). Mis à jour — README.md, docs/API.md, docs/ARCHITECTURE.md et ce suivi.

### Exploitation et limites

Démarrer MariaDB, vérifier 8080 et 5173, puis exécuter `.\mvnw.cmd spring-boot:run` dans backend et `npm.cmd run dev` dans frontend. Pour la soutenance, lancer `java database/Soutenance.java` depuis la racine puis exécuter la ligne DB_NAME affichée avant le lancement de Spring dans le même terminal. Générer un nouveau jeu juste avant la présentation. L’heure provient de Java en zone Africa/Casablanca pour éviter un décalage avec le serveur SQL. Aucune insertion de démonstration sur playpass_db. Sommes de contrôle identiques pour les cinq tables avant et après les vérifications de la partie 7.

Les compilations ont été séquencées et la mémoire des processus limitée localement. Aucune modification de la configuration Java ou MariaDB du projet. npm signale la dépréciation d’ESLint 9 et le script d’installation d’esbuild. La copie neuve utilise les outils et caches de la même machine. Les libellés des blocs courts sont abrégés et les détails restent accessibles au clic. La grille représente 24 heures civiles, sans distinction entre deux occurrences d’une heure lors d’un changement d’heure. L’historique ne connaît que les mouvements enregistrés et l’état technique actuel.

## Complément du 17 décembre 2026 — Encaissement groupé et en-tête

- [x] Dans En attente, bouton violet à droite des onglets sur ordinateur et sous les onglets sur mobile. Désactivé quand seules les journées précédentes restent impayées.
- [x] Sélection initiale des clôtures impayées du jour selon la date serveur de Casablanca. Décochage, total en centimes, espèces ou carte, confirmation explicite, annulation et protection du double clic. L’encaissement individuel reste disponible.
- [x] POST /api/encaissements/groupe dans EncaissementController et EncaissementService. ReglementGroupeRequest et ReglementGroupeResponse. Verrous croissants, transaction unique, tarif figé au démarrage, contrôle BigDecimal du montant de clôture et du total confirmé. Un règlement distinct par partie. Aucun changement de schéma.
- [x] ReglementGroupeModal et ModePaiement partagé avec ReglementModal. Encaissement.jsx et encaissementService.js actualisent la caisse. Les autres onglets du navigateur sont avertis par BroadcastChannel via useSalle. L’historique et les graphiques sont relus à l’ouverture des onglets.
- [x] Badge retiré dans Layout.jsx, état inutilisé supprimé dans App.jsx et useSalle.js. Date et heure visibles à droite sur les six pages. Styles dans index.css et encaissement.css. Gestion des erreurs conservée et GET /api/health vérifié après redémarrage.

### Vérifications complémentaires

Le premier nettoyage Maven a rencontré le JAR ouvert par le serveur local. Après arrêt de cette instance, exécution séquentielle réussie de Maven clean package (164 tests H2), Maven -Dtest=*IT test (9 tests MariaDB sur playpass_resa_test_261216), npm run lint et npm run build. **173 tests distincts, 0 échec, 0 erreur, 0 ignoré**. Les 162 tests antérieurs sont conservés. Les 10 ajouts dans EncaissementTest et le test supplémentaire dans EncaissementMariaDbIT couvrent notamment le passage à minuit, les montants, les doubles paiements, la concurrence et le retour arrière après insertion de deux reçus.

Playwright avec Chrome sur une base de démonstration séparée, aux largeurs 1440, 1024, 820, 768, 390 et 320 px. Conflit réel entre deux fenêtres, refus du groupe et actualisation. Double clic sur une sélection de deux parties à 1 MAD, un seul envoi et deux règlements par carte. Recettes du tableau de bord ouvert dans une autre fenêtre passées de 70 à 72 MAD. Dernier encaissement du jour en espèces sur mobile. L’impayé de la veille reste accessible individuellement. Historique et graphique affichés. Absence de badge et présence des deux éléments de l’horloge sur les six pages.

37 opérations OpenAPI après relance. Sommes de contrôle de postes, reservations, parties, reglements et decisions_partie inchangées sur playpass_db. Aucun paiement de test dans la base du gérant.
