# Architecture de PlayPass

## Parcours d’une modification

1. Le gérant ouvre la fiche depuis `pages/Postes.jsx`. Le composant `components/postes/PosteModal.jsx` reprend les valeurs, contrôle le formulaire et prépare les champs autorisés.
2. `services/posteService.js` utilise le client Axios de `api/client.js` pour envoyer un PUT JSON. Le client centralise l’adresse, le délai et les erreurs réseau.
3. `PosteController` reçoit un `PosteRequest`. Bean Validation vérifie les contraintes simples. Le constructeur du DTO réduit les suites d’espaces.
4. `PosteService` ouvre une transaction, retrouve le poste, vérifie les doublons et les manettes. `PosteMapper` copie les données autorisées. `PosteRepository` écrit via JPA dans MariaDB. Le flush applique les contraintes et met à jour les dates avant de construire la réponse.
5. Le serveur renvoie un `PosteResponse`. React ferme la fenêtre et `hooks/useSalle.js` recharge liste et statistiques pour les pages concernées.

## Backend

Dans `backend/src/main/java/com/emsi/playpass`, `PlayPassApplication` lance Spring Boot.

| Dossier | Responsabilité |
| --- | --- |
| config | WebConfig autorise l’origine React locale et configure le titre OpenAPI. |
| controller | PosteController expose les routes des postes. HealthController exécute SELECT 1 sans renvoyer les paramètres de connexion. |
| dto | PosteRequest, EtatRequest, PosteResponse et Statistiques délimitent les contrats HTTP. |
| entity | Poste correspond à la table postes. Les dates sont gérées par Hibernate. |
| enums | TypeActivite et EtatTechnique sont persistés en texte. Statut est calculé. |
| exception | ErreurMetier indique le champ et le code HTTP. ApiErrors centralise les erreurs JSON. |
| mapper | PosteMapper sépare les valeurs persistées de la réponse publique. |
| repository | PosteRepository assure les accès JPA et la recherche par nom. |
| service | PosteService applique les règles métier, filtre les résultats et calcule les compteurs. |

`resources/application.properties` décrit la connexion et impose la validation du schéma. `database/init.sql` crée les postes, `database/02_reservations.sql` ajoute les réservations et `database/03_parties.sql` les parties. Le jeu de démonstration est autonome. Les tests de `src/test` créent un schéma H2 volatile distinct.

La contrainte unique de MariaDB complète le contrôle applicatif en cas de requêtes concurrentes. La collation utf8mb4_unicode_ci peut aussi rapprocher des noms accentués. Les montants utilisent BigDecimal et DECIMAL(10,2).

## Frontend

- `main.jsx` monte React et BrowserRouter. `App.jsx` gère les routes, le chargement, l’erreur et la relance.
- `components/layout` contient la navigation, l’horloge locale et l’indicateur du serveur. L’indicateur suit les lectures réelles de la salle, renouvelées toutes les quinze secondes sur un onglet visible et au retour sur cet onglet.
- `components/common` regroupe le dialogue natif, les icônes et les badges. `assets` contient les trois illustrations SVG.
- `pages/Dashboard.jsx` utilise les compteurs de l’API et déduit les disponibilités par activité de la liste. `pages/Postes.jsx` filtre cette même liste en mémoire pour une recherche instantanée à l’échelle d’une salle.
- `utils/postes.js` rassemble les libellés, le format monétaire et les contrôles de saisie. `index.css` complète les utilitaires Tailwind pour la palette et les écrans mobiles.

## Réservations

Une ligne de `reservations` appartient à un poste via `poste_id` (ManyToOne LAZY, clé étrangère restrictive). Les requêtes de liste chargent le poste dans la même lecture avec JOIN FETCH. L’historique conserve le client, son téléphone facultatif, le nombre de joueurs, le commentaire, le statut et les dates de création, modification et annulation. Le nom et le type affichés du poste sont ses valeurs actuelles.

`TempsConfig` fournit une Clock Africa/Casablanca injectable. Le début et la fin sont des DATETIME(6) locaux. Le serveur ajoute les minutes entières positives au début, le mapper déduit la durée de ces deux dates. Le modèle utilise l’heure civile locale. Une heure répétée lors d’un changement d’heure n’est pas distinguée par son décalage UTC.

`ReservationController` et `ReservationService` gèrent la saisie et les transitions. EN_ATTENTE peut devenir CONFIRMEE ou ANNULEE, CONFIRMEE peut devenir ANNULEE. Seule CONFIRMEE bloque. Une annulation conserve la ligne et renseigne dateAnnulation. Une réservation finie est en lecture seule et garde son statut.

### Disponibilité et concurrence

`DisponibiliteService` partage le contrôle entre la prévisualisation et les opérations d’écriture. La requête `ReservationRepository.conflits` applique le test suivant sur un même poste, hors identifiant en modification.

```text
début demandé < fin existante ET fin demandée > début existant
```

La borne de fin est exclue. Une réservation de 18 h à 19 h laisse le créneau de 19 h libre. Une demande en attente est aussi contrôlée contre les confirmations existantes. Un jour est l’intervalle entre deux minuits consécutifs. Le même principe d’intersection inclut les réservations à cheval sur deux jours.

1. Une écriture ouvre une transaction READ_COMMITTED. Pour une réservation existante, le service verrouille sa ligne et vérifie la version fournie par React.
2. Il prend un verrou PESSIMISTIC_WRITE sur le poste. Pour une réaffectation, les deux postes sont verrouillés par identifiant croissant. Les modifications techniques et suppressions passent aussi par ce verrou.
3. Après acquisition, la lecture des conflits voit les écritures déjà validées, même si la transaction a commencé avant leur validation. Le verrou de poste sérialise aussi les demandes sur un créneau initialement vide. Une liste de disponibilités ne garantit donc jamais une réservation à elle seule.
4. Le service contrôle le poste, les manettes, les dates et les conflits avant modification. L’écriture et la libération des verrous interviennent dans la même transaction. Une erreur métier annule la transaction. Les conflits sont renvoyés en 409.

Tout historique empêche la suppression du poste. Les confirmations non terminées empêchent la mise hors service, le changement de type et une réduction incompatible des manettes. Une demande en attente doit repasser les contrôles à sa confirmation.

### Affichage

DisponibiliteService.EtatSalle applique une seule priorité aux fiches et compteurs. Une partie active rend le poste OCCUPE, puis viennent HORS_SERVICE, RESERVE et LIBRE. Les identifiants occupés et réservés sont obtenus par deux requêtes groupées.

`pages/Reservations.jsx` charge la journée et ses statistiques, filtre la liste et la pagine par douze lignes. `ReservationModal` interroge l’API après une courte pause et annule les requêtes devenues obsolètes. `ReservationTable` et `ReservationDetailsModal` présentent les actions autorisées. `reservationService.js` utilise le client Axios existant.

## Parties

Partie référence un poste et, éventuellement, une réservation unique. Les deux clés étrangères interdisent la suppression des références historiques. Le type d’activité et le tarif horaire BigDecimal sont copiés à l’ouverture. Le nom du poste reste lu depuis Poste. La durée est calculée à partir des deux dates réelles, sans colonne redondante.

PartieService utilise les transactions READ_COMMITTED de la partie 2. Le démarrage sur réservation verrouille d’abord la réservation, puis le poste. Le démarrage direct verrouille le poste puis lit les conflits confirmés sans verrouiller de réservation supplémentaire. La clôture lit uniquement l’identifiant du poste, le verrouille puis verrouille la partie avant de fixer sa première fin réelle. Un index unique sur la colonne virtuelle poste_actif garantit une seule partie EN_COURS par poste. Les parties terminées ont une valeur NULL dans cet index.

La fin prévue est une échéance. Seule la clôture passe le statut à TERMINEE. DisponibiliteService vérifie à la fois les parties et les confirmations. Tant que la fin prévue est future, les réservations débutant à cette fin ou plus tard restent possibles. Une fois la fin atteinte, la libération du poste est inconnue et toute nouvelle réservation sur ce poste est bloquée. La clôture ne modifie jamais le statut de la réservation liée.

PartieMapper fournit l’heure du serveur, les indicateurs d’alerte et la durée en secondes. Dans React, Parties.jsx recalcule chaque seconde l’écart avec la fin prévue à partir de l’heure serveur et de performance.now(). Une seule minuterie anime les cartes actives. Elle est arrêtée au démontage et dans l’historique. La synchronisation de la salle actualise la liste et les conflits toutes les quinze secondes sur un onglet visible.

## Décisions et transferts

`ProlongationService` lit l’horloge de Casablanca et consulte `DisponibiliteService` sans écrire pendant le calcul des propositions. À la confirmation, la transaction en READ_COMMITTED verrouille les postes par identifiant croissant puis la partie. Elle contrôle à nouveau la source, la révision et les disponibilités. Les réservations et démarrages passent par les mêmes verrous de poste. Une nouvelle décision rend la révision précédente obsolète.

`decisions_partie` conserve les décisions et le créneau validé. Un transfert prévu protège la destination sur [début, fin[. La partie reste sur sa source jusqu’à l’exécution explicite. Le transfert effectif modifie le poste et la fin prévue de la même partie. Le début réel, le tarif et la réservation d’origine restent inchangés. L’annulation ou la clôture retire la protection. Le filtrage temporel exclut les créneaux expirés sans tâche planifiée.

## Accueil des groupes

`SuggestionService` utilise l’horloge et les contrôles techniques de `DisponibiliteService`. Il lit les parties actives et regroupe par poste les intervalles confirmés dans l’horizon. Pour chaque poste compatible, il avance le début candidat jusqu’à la fin des obstacles successifs. Les intervalles consécutifs restent possibles sans arrondi de l’heure de départ. L’alternative est bornée par le premier obstacle de son poste et le début principal.

Le tableau de bord transmet les options à `PartieModal` ou `ReservationModal`. Une suggestion ne crée aucun état persistant. Les validations empruntent les transactions et verrous des parties 2 et 3.

## Partie 6 — Encaissement

### Cycle de vie

La clôture reste une opération de `PartieService.cloturer`. Sous le verrou existant, `TarificationService.calculer` multiplie le tarif initial par les secondes entières de `Duration.between(debutReel, finReelle)` puis divise par 3600 avec `BigDecimal`, échelle 2 et `HALF_UP`. Aucun arrondi intermédiaire. Les fractions de seconde sont ignorées comme dans la durée affichée. Une partie très courte peut donc valoir 0,00 MAD. Aucune multiplication par joueur. Tout le temps joué, y compris avant et après transfert, est facturé au tarif initial. Une clôture répétée conserve la première fin et le premier montant.

`Partie.montant` est le montant dû. `Reglement.montant` conserve le montant réellement enregistré, recopié depuis la partie. Le statut de paiement est déduit de la présence du reçu pour les parties terminées. Le règlement ne change aucune disponibilité. La migration 06 reprend uniquement les montants absents calculables. Les données insuffisantes restent signalées et non encaissables. La référence est générée avec un UUID. Le nom du poste est lu sur le poste final et peut suivre ses renommages.

### Notions Java appliquées

| Notion | Application |
|---|---|
| JPA et Hibernate | `Reglement` possède la relation `@OneToOne` vers `Partie`. `ReglementRepository.chercher` charge le poste et la réservation facultative dans la requête filtrée. `PartieService.liste` récupère les identifiants payés en lot. |
| Transactions et concurrence | `EncaissementService.encaisser` utilise READ_COMMITTED, `PartieRepository.verrouiller` en PESSIMISTIC_WRITE puis `existsByPartieId` et `saveAndFlush`. La contrainte unique sur partie_id reste le dernier contrôle. |
| JDBC | `RecettesService` utilise JdbcTemplate en lecture seule. Les agrégats sur les règlements ne joignent aucune collection. Les jours commencent à minuit et excluent le minuit suivant. |
| Streams, lambdas | `EncaissementService.historique` transforme les entités en DTO. `RecettesService.evolution` complète les sept journées et `parActivite` les trois activités. |
| Entrées et sorties | `ExportReglements.generer` utilise un Writer UTF-8 et try-with-resources. Les guillemets sont doublés, les caractères de contrôle neutralisés et les amorces de formule préfixées d’une apostrophe. |
| Exceptions et JSON | `ErreurMetier` et `ApiErrors` traduisent les conflits, données invalides et erreurs d’export. Jackson sérialise les records `EncaissementResponse`, `ReglementRequest` et `Recettes`. |
| Multithreading | `EncaissementMariaDbIT.concurrenceEtRedemarrage` utilise ExecutorService, CyclicBarrier, deux transactions et deux connexions vérifiées. Un deuxième contexte Spring relit le reçu après fermeture du premier. |

### Interface

`ReglementModal` est partagé entre la clôture, l’historique des parties et la caisse. Un verrou React et un bouton désactivé limitent les doubles clics. Le serveur reste responsable du contrôle. Le tableau de bord et la page caisse relisent les chiffres après une opération ou lors du rafraîchissement périodique. Les graphiques Recharts sont chargés à l’ouverture de l’onglet Statistiques. La page conserve les filtres lors d’un changement d’onglet. L’historique et le CSV utilisent le même service de recherche. Ils sont chargés en mémoire, ce qui convient à la salle de démonstration. Aucun traitement bancaire externe ni stockage de données de carte.

## Planning journalier

`PlanningController.lire` délègue à `PlanningService.lire` dans une transaction de lecture. Le service prend un seul instant auprès de DisponibiliteService, détermine les deux minuits locaux puis construit PlanningResponse avec ses records Ligne et Evenement. Aucune table supplémentaire ni tâche de synchronisation.

Les quatre lectures groupées portent sur les postes, les décisions de transfert, les parties intersectant le jour ou encore actives et les réservations confirmées. Les associations nécessaires sont chargées avec les événements pour éviter une requête par ligne. Le service conserve les mouvements utiles même si la destination ne fait pas partie des postes filtrés. Le regroupement par identifiant de partie restitue les périodes successives jusqu’à chaque traitement effectif. La protection de la destination avant une arrivée tardive est distincte du temps joué.

La projection découpe les intervalles à minuit et retire de la réservation les périodes de jeu liées sur le même poste. Une clôture anticipée laisse le reliquat visible. Les chevauchements avec une autre partie restent affichés. Un dépassement bloque les propositions futures jusqu’à clôture. L’état technique ne possède pas de journal historique.

React utilise une échelle civile de 144 px par heure. Les quarts d’heure servent de repères. Les événements contigus réutilisent une piste et les chevauchements occupent des pistes distinctes. L’agenda mobile reprend les mêmes données et calcule les espaces libres avant masquage des événements. Les détails passent par les services et formulaires existants, qui revérifient les écritures sous transaction.

La page conserve la grille lors des relectures du même jour, ignore les réponses obsolètes et nettoie les minuteurs au démontage. Elle recale son horloge sur heureServeur et relit le planning toutes les 15 secondes, à la demande et après mutation. Voir les [six diagrammes](DIAGRAMMES.md) et [l’audit Java](NOTIONS_JAVA.md).
