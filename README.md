# PlayPass

Projet de programmation avancée de 4IIR à l’EMSI. La partie 1 permet au gérant de suivre l’état de sa salle, de rechercher des postes et de gérer leurs caractéristiques et tarifs en dirhams marocains. L’application est locale et sans authentification. La partie 2 ajoute les réservations de billards, baby-foots et PS5. Le gérant peut enregistrer une demande, vérifier les disponibilités, confirmer, modifier ou annuler un créneau et consulter l’historique par jour. La partie 3 couvre le démarrage de parties, leur suivi et leur clôture. La partie 4 ajoute les décisions de fin de partie, les prolongations et les transferts. La partie 5 ajoute l’accueil des groupes et les suggestions de créneaux. La partie 6 ajoute la tarification, la caisse, les statistiques de recettes et l’export CSV. La partie 7 réunit les occupations et les actions du gérant dans le [planning journalier](http://localhost:5173/planning).

## Organisation

- `backend/` contient l’API Java 21, Spring Boot 3.5.16, Spring Web, JPA, Hibernate 6.6.53.Final, Bean Validation, MariaDB Connector/J 3.5.8 et Springdoc 2.8.16.
- `frontend/` contient React 19, Vite 7, React Router, Axios, Tailwind CSS 4, Lucide, Inter et Recharts.
- `database/` contient le schéma et le jeu de démonstration indépendants.
- [Architecture](docs/ARCHITECTURE.md) · [API](docs/API.md) · [Avancement](SUIVI_AVANCEMENT.md)

## Planning et soutenance

[Installation Windows](docs/GUIDE_INSTALLATION.md) · [Démonstration de dix minutes](docs/GUIDE_DEMONSTRATION.md) · [Notions Java](docs/NOTIONS_JAVA.md) · [Diagrammes Mermaid](docs/DIAGRAMMES.md)

Depuis **Planning**, choisir la date et filtrer par activité, poste ou événement. **Maintenant** recentre la grille sur l’heure du serveur à Casablanca. Sur téléphone, consulter l’agenda par poste. Cliquer sur un intervalle futur libre pour préparer une réservation ou sur un événement pour agir. La grille est relue toutes les 15 secondes et après chaque opération. Une fin prévue reste une estimation jusqu’à la clôture manuelle.

Aucune migration depuis la partie 6. Pour préparer la soutenance, lancer `java database/Soutenance.java` depuis la racine puis appliquer la ligne DB_NAME affichée dans le terminal de Spring avant le démarrage. Chaque exécution crée une base locale distincte avec 11 postes. Suivre le guide pour les horaires relatifs et les contrôles avant écriture.

Dernière vérification du 17 décembre 2026, 173 tests distincts réussis dont 9 sur MariaDB, lint, build, parcours Chrome et 37 opérations Swagger. Voir le [suivi détaillé](SUIVI_AVANCEMENT.md).

## Préparation sous Windows

Utiliser PowerShell à la racine du projet. Prévoir un JDK 21 avec javac, Node.js et npm (testés avec 26.15.0 et 11.21.3), XAMPP avec MariaDB et une connexion Internet pour la première installation. Maven 3.9.14 est fourni via le Wrapper. Sous Linux, utiliser `sh mvnw` depuis backend.

### Base de données

1. Dans XAMPP Control Panel, démarrer MySQL (MariaDB 10.4.32 sur cette machine). Démarrer aussi Apache pour utiliser [phpMyAdmin](http://localhost/phpmyadmin/).
2. Dans phpMyAdmin, choisir **Importer** au niveau du serveur puis sélectionner `database/init.sql` en UTF-8. Le script crée `playpass_db` et `postes` en utf8mb4. Conserver le nom par défaut ou adapter les deux scripts si vous choisissez un autre nom.
3. Sélectionner **playpass_db** à gauche puis importer `database/02_reservations.sql` dans cette base. Le script ne choisit aucune base par défaut. Il ajoute une table vide, ses contraintes et ses index. Il peut être rejoué.
4. Toujours dans **playpass_db**, importer `database/03_parties.sql`.
5. Importer `database/04_prolongations.sql` dans **playpass_db** via phpMyAdmin. Le script crée `decisions_partie` et ses index sans modifier les données existantes. La partie 5 ne nécessite aucune migration.
6. Sur une installation déjà en partie 5, seule cette étape SQL est nécessaire. Sauvegarder la base, arrêter le backend puis sélectionner la base cible dans phpMyAdmin et importer `database/06_encaissements.sql`. Le script ajoute `parties.montant`, crée `reglements` et calcule les montants historiques sans créer de paiement. Contrôler la liste finale des parties à vérifier, puis relancer Spring Boot.
7. Facultatif, uniquement sur une base de travail vide nommée playpass_db. Le script `database/demo.sql` sélectionne cette base explicitement. Pour la soutenance, utiliser le générateur isolé décrit plus haut. Les dix postes donnent huit disponibles et deux hors service. Un nouvel import ignore les noms déjà présents et réinsère les noms absents, y compris ceux supprimés ou renommés. Aucun chargement automatique au démarrage.

Sur ce poste, la migration est déjà appliquée. Les postes existants sont conservés. Aucune réservation de démonstration n’est injectée. Seul MariaDB doit continuer à fonctionner pour l’application.

### Backend

Dans un premier terminal, utiliser le chemin du JDK installé, ici le JDK JetBrains vérifié localement.

```powershell
$env:JAVA_HOME = "$HOME\.jdks\jbr-21.0.11"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
javac -version
Set-Location .\backend
.\mvnw.cmd -version
.\mvnw.cmd spring-boot:run
```

Spring lit les réglages suivants dans le terminal du backend. Définir les variables avant le lancement si nécessaire.

| Variable | Valeur locale par défaut |
| --- | --- |
| DB_HOST | localhost |
| DB_PORT | 3306 |
| DB_NAME | playpass_db |
| DB_USERNAME | root |
| DB_PASSWORD | vide sur cette installation XAMPP vérifiée |

Pour un compte protégé, saisir le secret dans le terminal. Éviter de placer des identifiants dans Git.

```powershell
$env:DB_USERNAME = 'playpass'
$env:DB_PASSWORD = [Net.NetworkCredential]::new('', (Read-Host 'Mot de passe MariaDB' -AsSecureString)).Password
```

Cet exemple suppose que le compte existe et peut lire et modifier les postes. Le backend écoute sur la boucle locale. Garder cet usage local en l’absence d’authentification.

- [Connexion à la base](http://localhost:8080/api/health)
- [Liste JSON](http://localhost:8080/api/postes)
- [Swagger UI](http://localhost:8080/swagger-ui/index.html) et [OpenAPI JSON](http://localhost:8080/v3/api-docs)

### Interface

Dans un deuxième terminal à la racine, installer les dépendances la première fois ou après une modification du verrou npm.

```powershell
Set-Location .\frontend
npm ci
npm run dev
```

Ouvrir [le tableau de bord](http://localhost:5173/), [les postes](http://localhost:5173/postes), [les réservations](http://localhost:5173/reservations) ou [les parties](http://localhost:5173/parties). Pour changer d’API, copier `.env.example` vers `.env` dans frontend, ajuster `VITE_API_URL` et relancer Vite. La valeur par défaut est `http://localhost:8080/api`. Les variables VITE sont publiques.

### Vérifications

Arrêter les serveurs avec Ctrl+C avant une reconstruction complète. Depuis la racine, dans le terminal configuré pour Java 21, exécuter les commandes suivantes.

```powershell
Set-Location .\backend
.\mvnw.cmd clean test
.\mvnw.cmd clean package
Set-Location ..\frontend
npm run lint
npm run build
```

Les tests MockMvc et JUnit utilisent H2 uniquement en mémoire, avec annulation des transactions. Le paquet exécutable est `backend/target/playpass-1.0.0.jar`. La compilation React produit `frontend/dist/`.

### Suivre une partie

- **Parties en cours → Nouvelle partie** permet de choisir une activité, un poste libre, un nombre de joueurs et une durée en minutes. Le serveur refuse tout chevauchement avec une réservation confirmée. La fin peut coïncider exactement avec le début de la réservation suivante.
- Dans **Réservations**, le bouton de lecture **Démarrer la partie** apparaît pour les confirmations dont le créneau a commencé et n’est pas terminé. Le démarrage tardif conserve la fin réservée. Une réservation utilisée ne peut plus être modifiée, annulée ni rejouée.
- Les chronomètres sont recalés sur l’heure serveur. À cinq minutes de la fin, un badge orange apparaît. Le dépassement et le conflit éventuel avec la réservation suivante sont signalés. Le poste reste occupé jusqu’à la clôture manuelle.
- **Clôturer la partie** demande une confirmation. **Historique** affiche les heures réelles et la durée. Une réservation encore valide continue de retenir le poste jusqu’à sa fin. Le tarif horaire est figé au démarrage. La clôture calcule le montant. Le règlement peut être enregistré immédiatement ou plus tard.

### Réservations et vérifications MariaDB

Les horaires sont ceux de Casablanca. Dans **Réservations**, choisir une date, puis **Nouvelle réservation**. Renseigner le client, les joueurs, une activité, une heure et une durée. Les postes indisponibles affichent leur motif. Une demande en attente ne bloque pas le poste. La confirmation contrôle de nouveau le créneau. Le tableau de bord se rafraîchit toutes les 15 secondes quand l’onglet est visible.

La suite habituelle inclut 19 tests de postes, 47 tests de réservations, 15 tests de parties, 18 tests de prolongation, 12 tests de suggestions, 34 tests de caisse et 19 tests de planning sur H2, soit 164 tests. Neuf tests d’intégration MariaDB s’exécutent séparément. Ils nécessitent le serveur XAMPP local sur 3306 et une base dédiée **playpass_resa_test_261216**. Les tests vérifient son nom avant écriture et y conservent des données de test. Ne jamais utiliser la base du gérant pour ces scénarios.

Pour préparer cette base sur une autre machine, depuis la racine, avec le client XAMPP local et un compte autorisé à créer des bases, utiliser les commandes suivantes. L’option -p demande le mot de passe du compte. Adapter le nom d’utilisateur si nécessaire.

```powershell
$schema = Get-Content database/init.sql,database/02_reservations.sql,database/03_parties.sql,database/04_prolongations.sql,database/06_encaissements.sql -Raw -Encoding UTF8
$schema -replace 'playpass_db','playpass_resa_test_261216' | & C:\xampp\mysql\bin\mysql.exe -u root -p
Set-Location backend
.\mvnw.cmd '-Dtest=ReservationMariaDbIT,ReservationPersistanceIT,PartieMariaDbIT,ProlongationMariaDbIT,EncaissementMariaDbIT' test
```

Sur cette machine la base de test est déjà prête. Les tests lancent deux transactions simultanées pour les créations et confirmations, puis un test redémarre le contexte Spring et relit la réservation avec un nouveau pool JDBC.

Les tests de parties sur MariaDB synchronisent deux démarrages concurrents puis un démarrage et une confirmation incompatibles sur deux connexions distinctes. Pour rejouer le scénario Billard 02 sans changer l’heure de Windows, utiliser le test à horloge contrôlée depuis le dossier backend.

```powershell
.\mvnw.cmd '-Dtest=PartieApiTest#demonstrationBillard02' test
```

Le créneau de 18 h à 18 h 30 démarre réellement à 18 h 05. Le test vérifie l’alerte à 18 h 25, le dépassement à 18 h 32 et la clôture à 18 h 35, soit 1 800 secondes de jeu.

#### Scénario manuel sur une base de test

Importer les postes de démonstration en **adaptant aussi USE dans demo.sql à la base de test**. Dans le terminal backend, définir `$env:DB_NAME = 'playpass_resa_test_261216'` avant démarrage. À la fin, arrêter le backend puis utiliser un nouveau terminal pour la base habituelle.

1. Choisir une date future libre. Confirmer Amine sur Billard 01 de 18 h à 19 h. Vérifier que Sara ne peut pas commencer à 18 h 30.
2. Confirmer Yassine de 19 h à 19 h 30. Annuler Amine puis confirmer Sara de 18 h à 19 h. Contrôler les deux confirmations et l’annulation.
3. Demander quatre joueurs sur PS5 02 équipée de deux manettes, puis sélectionner Billard 04 hors service. Vérifier les motifs.
4. Enregistrer une demande en attente, la modifier, la confirmer et vérifier le tableau de bord. Tester aussi une réservation à 23 h 45 pendant 30 minutes sur deux journées.

### Prolonger une partie

Dans **Parties en cours**, choisir **Prolonger**, saisir les minutes et consulter le récapitulatif. Seule la confirmation protège le créneau. À cinq minutes de la fin, le gérant peut aussi reporter sa décision ou maintenir la fin prévue. La clôture reste manuelle.

Pour changer de poste, confirmer la destination puis choisir **Effectuer le transfert** à l’heure indiquée. Un retard réduit le temps restant. Si le créneau est inutilisable, annuler le transfert et recalculer les propositions.

Depuis `backend`, exécuter `.\mvnw.cmd '-Dtest=ProlongationTest' test` pour rejouer les deux essais indépendants de Billard 02 à 18 h 25. Pour 30 minutes demandées, le gérant obtient 15 minutes sur place jusqu’à 18 h 45 ou un transfert sur Billard 01 de 18 h 30 à 19 h.

Pour la partie 4, les 99 tests H2 et 7 tests MariaDB ont réussi, ainsi que le lint et le build React. Le parcours a été vérifié avec Playwright dans Chrome sur une base isolée, y compris le recalcul après conflit. Voir [le suivi](SUIVI_AVANCEMENT.md) pour les limites et [l’API](docs/API.md) pour les cinq opérations.

### Accueillir un groupe

Depuis le tableau de bord, cliquer sur **Accueillir un groupe**, choisir l’activité, les joueurs et la durée, puis lancer la recherche. Une partie en cours rend la disponibilité estimée. Un poste en dépassement est exclu jusqu’à la clôture.

- Pour jouer tout de suite, **Démarrer une partie** ouvre le formulaire prérempli.
- Pour un départ futur, **Préparer une réservation** reprend le poste et l’horaire. Compléter le nom du client, puis valider.
- Une autre activité peut occuper l’attente. Elle nécessite une validation distincte. Après un conflit ou un délai, utiliser **Recalculer les propositions**.

La recherche ne bloque aucun poste. L’horizon couvre le créneau complet. Pour le régler, ajouter par exemple `playpass.suggestions.horizon-heures=12` aux propriétés Spring Boot puis redémarrer le backend. Par défaut, il vaut 24 heures. Aucune migration supplémentaire après la partie 4.

Depuis `backend`, lancer `.\mvnw.cmd '-Dtest=SuggestionTest' test` pour reproduire le cas de 18 h. Billard 01 n’offre que 20 minutes. Billard 02 permet une heure de jeu à 18 h 30. Baby-foot 01 est proposé pour les 20 premières minutes d’attente.

Playwright a vérifié dans Chrome les formulaires préremplis, leur validation séparée et le recalcul après un conflit 409 sur mobile. Le temps d’attente est celui de la dernière recherche. Les services vérifient les disponibilités lors de la validation.

### Encaissement

Après clôture, le récapitulatif indique la durée réelle et le prix calculé par le serveur. **Encaisser maintenant** permet de choisir les espèces ou la carte puis de confirmer le règlement. Le mode carte consigne un paiement réalisé sur un terminal externe. Aucune coordonnée bancaire n’est demandée. **Encaisser plus tard** conserve la partie dans [Encaissement](http://localhost:5173/encaissement) et dans l’historique des parties.

Dans **En attente**, **Tout encaisser aujourd'hui** regroupe les parties clôturées ce jour avec un montant vérifiable. Décocher les parties à laisser en attente, choisir un mode commun et confirmer uniquement après réception du total. En cas de conflit, actualiser la liste et vérifier les règlements avant de reprendre.

Les journées suivent Africa/Casablanca. La date du paiement détermine les recettes. Le reste à encaisser inclut toutes les parties terminées non réglées, sans limite de date. Les anciennes parties sans preuve de paiement restent en attente. Avant de les encaisser, vérifier les éventuels règlements effectués en dehors de PlayPass.

La durée facturée correspond aux secondes entières entre le démarrage et la clôture. Le tarif initial est conservé même après transfert. Le calcul utilise BigDecimal et un seul arrondi HALF_UP à deux décimales. Une partie très courte peut valoir 0,00 MAD.

#### Démonstration sans paiement sur la base principale

Dans `backend`, exécuter `.\mvnw.cmd '-Dtest=EncaissementTest#demonstration' test`. À horloge contrôlée, le billard de 18 h à 18 h 45 donne 30 MAD en espèces, la PS5 de 19 h à 20 h donne 30 MAD par carte et le baby-foot de 20 h à 20 h 30 laisse 10 MAD en attente. Le dernier paiement porte les recettes à 70 MAD. Une deuxième tentative sur le billard renvoie 409.

Pour une vérification manuelle, utiliser une base de démonstration distincte et définir `$env:DB_NAME` avec son nom avant de lancer Spring Boot. Vérifier soigneusement la base sélectionnée dans les scripts de création et de démonstration qui contiennent `USE playpass_db`.

1. Clôturer une partie et comparer le montant à la durée affichée. Reporter le paiement et vérifier le poste libéré et le solde sur le tableau de bord.
2. Régler depuis l’historique des parties. Contrôler le badge Payé et consulter la référence dans la caisse.
3. Filtrer l’historique par dates, mode et activité. Exporter en CSV puis comparer les lignes au tableau.
4. Changer la journée dans Statistiques. Vérifier le total, les modes, les trois activités et les sept jours, y compris une journée vide.

Voir [le contrat REST](docs/API.md), [les notions Java](docs/ARCHITECTURE.md) et [les vérifications et limites](SUIVI_AVANCEMENT.md).

### Dépannage

- **Java incorrect** — vérifier `$env:JAVA_HOME`, `Get-Command javac` et `.\mvnw.cmd -version`. JAVA_HOME doit pointer sur la racine du JDK.
- **Maven Central inaccessible** — essayer `Resolve-DnsName repo.maven.apache.org` puis `Test-NetConnection repo.maven.apache.org -Port 443`. Vérifier le proxy, les certificats du JDK et `$HOME\.m2\settings.xml`. Garder la vérification TLS active.
- **Connexion refusée** — vérifier le port MySQL de XAMPP, les variables DB et les droits du compte. Si Hibernate signale une table absente, vérifier la base sélectionnée puis importer le schéma. Un schéma existant incompatible nécessite une migration.
- **Port occupé** — identifier le processus avec `Get-NetTCPConnection -LocalPort 8080,5173 -State Listen`. Éviter de lancer deux instances.
- **Interface déconnectée** — ouvrir le lien de santé, vérifier l’adresse de l’API, utiliser localhost sur le port 5173 pour CORS, puis cliquer sur Réessayer. Si PowerShell bloque npm.ps1, utiliser `npm.cmd`.
