# PlayPass · Diagrammes pour la soutenance

Ces six diagrammes Mermaid décrivent les relations persistantes et les principaux appels. Les attributs de présentation et les accesseurs sont omis.

## 1. Classes et services

```mermaid
classDiagram
  class Poste {
    -Long id
    -String nom
    -TypeActivite type
    -EtatTechnique etatTechnique
    -BigDecimal tarifHoraire
    -Integer nombreManettes
  }
  class Reservation {
    -Long id
    -Long version
    -LocalDateTime dateHeureDebut
    -LocalDateTime dateHeureFin
    -StatutReservation statut
  }
  class Partie {
    -LocalDateTime debutReel
    -LocalDateTime finPrevue
    -LocalDateTime finReelle
    -BigDecimal tarifHoraire
    -BigDecimal montant
    +prolonger(Poste destination, LocalDateTime nouvelleFin)
    +cloturer(LocalDateTime instant, BigDecimal montant)
  }
  class DecisionPartie {
    -TypeDecision type
    -LocalDateTime traiteLe
    +planifier(Poste poste, int demande, LocalDateTime debut, LocalDateTime fin)
    +traiter(boolean executer, LocalDateTime instant)
    +revision() String
  }
  class Reglement {
    -BigDecimal montant
    -ModePaiement modePaiement
    -String reference
    -LocalDateTime datePaiement
  }
  Reservation "*" --> "1" Poste : poste
  Partie "*" --> "1" Poste : poste courant
  Partie "0..1" --> "0..1" Reservation : origine
  DecisionPartie "*" --> "1" Partie
  DecisionPartie "*" --> "1" Poste : source
  DecisionPartie "*" --> "1" Poste : destination
  Reglement "0..1" --> "1" Partie
  PartieService ..> TarificationService : calculer
  PartieService ..> ProlongationService : verrouillerPourCloture
  ReservationService ..> DisponibiliteService : verifier
  SuggestionService ..> DisponibiliteService : incompatibilite
  EncaissementService ..> Reglement : encaisser
  PlanningService ..> PlanningResponse : lire
```

## 2. Relations MariaDB

```mermaid
erDiagram
  POSTES ||--o{ RESERVATIONS : concerne
  POSTES ||--o{ PARTIES : accueille
  RESERVATIONS o|--o| PARTIES : origine
  PARTIES ||--o{ DECISIONS_PARTIE : journal
  POSTES ||--o{ DECISIONS_PARTIE : source
  POSTES ||--o{ DECISIONS_PARTIE : destination
  PARTIES ||--o| REGLEMENTS : paiement
  POSTES {
    bigint id PK
    varchar nom UK
    varchar type
    varchar etat_technique
    decimal tarif_horaire
    int nombre_manettes
  }
  RESERVATIONS {
    bigint id PK
    bigint poste_id FK
    bigint version
    varchar nom_client
    datetime date_heure_debut
    datetime date_heure_fin
    varchar statut
  }
  PARTIES {
    bigint id PK
    bigint poste_id FK
    bigint reservation_id FK,UK
    bigint poste_actif UK "colonne generee"
    datetime debut_reel
    datetime fin_prevue
    datetime fin_reelle
    varchar statut
    decimal tarif_horaire
    decimal montant
  }
  DECISIONS_PARTIE {
    bigint id PK
    bigint partie_id FK
    bigint source_id FK
    bigint destination_id FK
    varchar type
    datetime debut
    datetime fin
    datetime traite_le
  }
  REGLEMENTS {
    bigint id PK
    bigint partie_id FK,UK
    varchar reference UK
    varchar mode_paiement
    decimal montant
    datetime date_paiement
  }
```

La colonne calculée poste_actif contient l’identifiant du poste uniquement durant le jeu. La colonne unique reservation_id empêche deux démarrages à partir de la même réservation. Le planning est calculé à la demande.

## 3. Architecture générale

```mermaid
flowchart LR
  G[Gérant] --> R[React et React Router]
  R --> A[Services Axios]
  A -->|HTTP et JSON| C[Contrôleurs Spring MVC]
  C --> S[Services métier]
  S --> H[Clock Africa/Casablanca]
  S --> D[Repositories Spring Data JPA]
  D --> J[Hibernate]
  J --> DB[(MariaDB)]
  S --> T[RecettesService et JdbcTemplate]
  T --> DB
  S --> M[Mappers et DTO]
  M --> C
  C -->|CSV| A
  E[ApiErrors] -->|400, 404, 409, 500| A
  S -.-> E
  C -.-> SW[Springdoc et Swagger UI]
```

## 4. Création puis confirmation d’une réservation

```mermaid
sequenceDiagram
  actor G as Gérant
  participant UI as ReservationModal
  participant API as ReservationController
  participant S as ReservationService
  participant D as DisponibiliteService
  participant R as ReservationRepository
  G->>UI: Choisir le poste, le groupe et la durée
  UI->>API: GET /api/reservations/disponibilites
  API->>D: rechercher(...)
  D-->>UI: Liste et motifs
  UI->>API: POST /api/reservations
  API->>S: creer(demande)
  S->>D: verrouiller(posteId)
  S->>D: verifier(...)
  S->>R: saveAndFlush(r)
  S-->>UI: EN_ATTENTE avec version
  G->>API: PATCH /api/reservations/{id}/confirmer
  API->>S: confirmer(id, version)
  S->>R: verrouiller(id)
  S->>D: verrouiller(posteId)
  S->>D: verifier(...)
  alt Créneau disponible
    S->>R: saveAndFlush(r)
    S-->>G: CONFIRMEE
  else Conflit ou version périmée
    S-->>G: HTTP 409 via ApiErrors
  end
```

Le formulaire permet également de confirmer directement à la création. Un contrôle de version peut échouer avant la vérification du créneau.

## 5. Prolongation intelligente

```mermaid
sequenceDiagram
  actor G as Gérant
  participant C as ProlongationController
  participant S as ProlongationService
  participant D as DisponibiliteService
  participant P as PartieRepository
  participant J as DecisionPartieRepository
  G->>C: GET propositions avec minutes
  C->>S: propositions(id, minutes)
  S->>S: calculer(...)
  S-->>G: Options et révision
  G->>C: POST decisions
  C->>S: decider(id, demande)
  S->>D: verrouillerPostes(source, cible)
  S->>P: verrouiller(id)
  S->>S: Comparer la révision et recalculer
  alt Sur place
    S->>S: Partie.prolonger(cible, fin)
    S->>J: saveAndFlush(decision)
  else Transfert
    S->>J: saveAndFlush(decision TRANSFERT_PREVU)
    G->>C: PATCH effectuer à l'heure prévue
    C->>S: traiter(id, transfertId, true)
    S->>D: verrouillerPostes et contrôler les conflits
    S->>P: verrouiller(id)
    S->>S: Partie.prolonger et DecisionPartie.traiter
  end
  S-->>G: Partie actualisée ou conflit 409
```

Le verrouillage des postes suit les identifiants croissants. Le transfert conserve le tarif d’origine. Le planning utilise traiteLe pour séparer les occupations.

## 6. Clôture et encaissement

```mermaid
sequenceDiagram
  actor G as Gérant
  participant P as PartieService
  participant T as TarificationService
  participant C as EncaissementController
  participant S as EncaissementService
  participant R as PartieRepository
  participant V as ReglementRepository
  G->>P: cloturer(id) via PartieController
  P->>P: Verrouiller et traiter le transfert éventuel
  opt Partie encore active
    P->>T: calculer(tarif, debut, fin)
    T-->>P: Montant arrondi en MAD
    P->>P: Partie.cloturer(instant, montant)
  end
  P-->>G: Récapitulatif
  G->>C: POST encaissements immédiat ou différé
  C->>S: encaisser(demande)
  S->>R: verrouiller(partieId)
  S->>V: existsByPartieId(id)
  alt Partie terminée et non payée
    S->>V: saveAndFlush(reglement)
    S-->>G: HTTP 201 et référence
  else Paiement déjà effectué
    S-->>G: HTTP 409
  end
```

La validation et la clôture sont deux transactions séparées. Les statistiques sont relues via RecettesService sur la date effective du règlement.
