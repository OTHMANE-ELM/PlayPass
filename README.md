<div align="center">

# 🎮 PlayPass

### Application web de gestion intelligente d'une salle de jeux

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5.16-6DB33F)
![React](https://img.shields.io/badge/React-Frontend-61DAFB)
![MariaDB](https://img.shields.io/badge/MariaDB-Database-003545)
![Maven](https://img.shields.io/badge/Maven-Build-C71A36)

**Billard • Baby-foot • PlayStation 5**

Projet universitaire — Programmation avancée Java  
EMSI — 4IIR

</div>

---

## 📖 Présentation

PlayPass est une application web Full Stack destinée à la gestion
quotidienne d'une salle de jeux proposant plusieurs activités.

Elle permet au gérant de centraliser les réservations, de suivre
les parties en temps réel, d'optimiser l'utilisation des équipements
et de gérer les encaissements depuis une interface unique.

L'application intègre un système de suggestions permettant de
réduire le temps d'attente des clients et de faciliter la gestion
des prolongations selon les disponibilités.

## 🎯 Objectifs

- Digitaliser la gestion d'une salle de jeux.
- Éviter les conflits de réservation.
- Optimiser l'occupation des postes.
- Réduire le temps d'attente des clients.
- Automatiser le calcul des montants à payer.
- Faciliter le suivi des recettes.

## 🚀 Fonctionnalités

### Tableau de bord

- Vue globale de la salle.
- Statistiques des postes.
- Disponibilités par activité.
- Prochaines réservations.
- Aperçu financier.

### Gestion des postes

- Ajout, modification et suppression des équipements.
- Configuration des tarifs horaires.
- Gestion des postes hors service.
- Gestion du nombre de manettes PS5.
- Recherche et filtrage.

### Gestion des réservations

- Création, modification et confirmation.
- Annulation des réservations.
- Vérification automatique des disponibilités.
- Détection des chevauchements horaires.
- Protection contre les doubles réservations.

### Gestion des parties

- Démarrage avec ou sans réservation.
- Chronomètre en temps réel.
- Suivi du temps restant.
- Alertes cinq minutes avant la fin.
- Détection des dépassements.
- Historique des parties.

### Prolongations intelligentes

- Calcul du temps supplémentaire disponible.
- Vérification des réservations suivantes.
- Proposition d'un autre poste compatible.
- Gestion des transferts entre postes.

### Accueil et suggestions

- Recherche du premier créneau disponible.
- Estimation du temps d'attente.
- Proposition d'activités alternatives.
- Préparation automatique des formulaires.

### Planning interactif

- Visualisation journalière des postes.
- Affichage chronologique des réservations.
- Suivi des parties et des prolongations.
- Filtrage par activité.
- Consultation des détails depuis le planning.

### Encaissement et statistiques

- Calcul automatique du montant selon la durée réelle.
- Paiement immédiat ou différé.
- Encaissement individuel et groupé.
- Historique des règlements.
- Statistiques financières.
- Export des recettes au format CSV.

## 💡 Exemple d'utilisation

Un groupe de quatre personnes arrive à 18h00 et souhaite
jouer au billard pendant une heure.

Toutes les tables sont actuellement occupées.

PlayPass analyse les disponibilités et propose les solutions
suivantes.

| Proposition | Horaire |
|---|---|
| Prochain billard disponible | 18h30 – 19h30 |
| Temps d'attente | 30 minutes |
| Activité alternative | Baby-foot |
| Durée proposée | 20 minutes |

Le gérant peut ainsi proposer une activité au groupe
pendant son attente.

## 🛠️ Technologies utilisées

| Technologie | Utilisation |
|---|---|
| Java 21 | Développement backend |
| Spring Boot | API REST |
| Spring Data JPA | Accès aux données |
| Hibernate | Mapping objet-relationnel |
| JDBC | Requêtes SQL |
| Maven | Gestion des dépendances |
| React.js | Interface utilisateur |
| Vite | Environnement frontend |
| Axios | Communication HTTP |
| React Router | Navigation |
| Lucide React | Icônes |
| Recharts | Graphiques statistiques |
| MariaDB | Base de données relationnelle |
| phpMyAdmin | Administration de la base |
| Swagger / OpenAPI | Documentation de l'API |
| JUnit 5 | Tests automatisés |
| Playwright | Tests de l'interface |
| Git et GitHub | Gestion des versions |

## 🏗️ Architecture

L'application repose sur une architecture en couches
séparant l'interface utilisateur, la logique métier
et la persistance des données.

```mermaid
flowchart TD
    A[Interface React] -->|HTTP / JSON| B[API REST Spring Boot]
    B --> C[Controllers]
    C --> D[Services métier]
    D --> E[Repositories]
    E --> F[JPA / Hibernate]
    D --> G[JDBC]
    F --> H[(MariaDB)]
    G --> H
```

## 📁 Structure du projet

```text
playpass/
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/emsi/playpass/
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── entity/
│   │   │   │   ├── enums/
│   │   │   │   ├── exception/
│   │   │   │   ├── mapper/
│   │   │   │   ├── repository/
│   │   │   │   └── service/
│   │   │   └── resources/
│   │   └── test/
│   ├── pom.xml
│   └── mvnw.cmd
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── hooks/
│   │   ├── pages/
│   │   ├── services/
│   │   └── utils/
│   └── package.json
├── database/
├── docs/
├── .gitignore
└── README.md
```

## ⚙️ Installation et lancement

### 1. Prérequis

- JDK 21
- Node.js et npm
- XAMPP avec MariaDB
- Git
- VS Code ou IntelliJ IDEA

### 2. Cloner le projet

```bash
git clone https://github.com/VOTRE-UTILISATEUR/playpass.git
cd playpass
```

### 3. Configurer la base de données

1. Démarrer MySQL et Apache depuis XAMPP.
2. Accéder à http://localhost/phpmyadmin.
3. Créer la base de données `playpass_db`.
4. Importer les scripts SQL du dossier `database/`
   dans l'ordre indiqué dans le guide d'installation.
5. Vérifier les paramètres de connexion du backend.

Configuration locale par défaut :

| Paramètre | Valeur |
|---|---|
| Serveur | localhost |
| Port | 3306 |
| Base de données | playpass_db |

Consulter le guide d'installation pour la configuration
des identifiants de connexion.

### 4. Démarrer le backend

Dans un premier terminal PowerShell :

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

### 5. Démarrer le frontend

Dans un deuxième terminal ouvert à la racine du projet :

```powershell
cd frontend
npm install
npm run dev
```

### 6. Accéder à l'application

| Service | Adresse |
|---|---|
| Application | http://localhost:5173 |
| API REST | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| phpMyAdmin | http://localhost/phpmyadmin |

## 🧪 Tests

Exécuter les tests du backend :

```powershell
cd backend
.\mvnw.cmd clean test
```

Compiler le backend :

```powershell
.\mvnw.cmd clean package
```

Vérifier le frontend depuis son dossier :

```powershell
npm run lint
npm run build
```

Les tests couvrent notamment :

- Les règles de gestion.
- Les conflits horaires.
- Les opérations concurrentes.
- Les prolongations et transferts.
- Le calcul des tarifs.
- La prévention des doubles paiements.
- La persistance des données.
- Le planning journalier.

## 📚 Concepts de programmation Java

Ce projet mobilise plusieurs notions étudiées dans le
module de programmation avancée.

- Programmation orientée objet.
- Interfaces et encapsulation.
- Collections et généricité.
- Expressions lambda.
- Stream API.
- Gestion des exceptions.
- Entrées et sorties.
- Sérialisation et désérialisation JSON.
- JDBC.
- JPA et Hibernate.
- Transactions.
- Gestion de la concurrence.
- Tests multithreadés.
- Injection de dépendances.


## 📄 Documentation

| Document | Description |
|---|---|
| [Installation](docs/GUIDE_INSTALLATION.md) | Installation et configuration |
| [Architecture](docs/ARCHITECTURE.md) | Architecture technique |
| [API REST](docs/API.md) | Documentation des endpoints |
| [Diagrammes](docs/DIAGRAMMES.md) | Modélisation du système |
| [Notions Java](docs/NOTIONS_JAVA.md) | Concepts Java utilisés |
| [Démonstration](docs/GUIDE_DEMONSTRATION.md) | Scénario de présentation |

## 👥 Équipe

- EL MATLINI Othmane
- DRISSI TAHIRI Yahya
- BATTANI Yassine
- CHARAF Aimad

## 🎓 Cadre académique

**Établissement** : École Marocaine des Sciences de l'Ingénieur (EMSI)

**Filière** : Ingénierie Informatique et Réseaux

**Classe** : 4IIR

**Module** : Programmation avancée Java

---

<div align="center">

**PlayPass — Gestion intelligente d'une salle de jeux**

</div>
