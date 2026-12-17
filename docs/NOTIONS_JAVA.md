# Programmation avancée Java dans PlayPass

Chaque extrait provient du dépôt. Le lien pointe sur la déclaration ou l’instruction utile. Les numéros correspondent à cette version.

## Application et construction

### Programmation orientée objet

Un objet réunit des données et des comportements.

[Partie.java](../backend/src/main/java/com/emsi/playpass/entity/Partie.java#L50) · `Partie · prolonger`

```java
public void prolonger(Poste destination, LocalDateTime nouvelleFin) {
```

La même partie change de poste et de fin prévue. Elle conserve son identité, son début et son tarif.

### Encapsulation

Le code limite l’accès direct à l’état interne.

[Partie.java](../backend/src/main/java/com/emsi/playpass/entity/Partie.java#L56) · `Partie · cloturer`

```java
private BigDecimal montant;
```

Le montant est privé et ne possède pas de setter public. La méthode de clôture ne le fixe que si la partie est encore en cours.

### Héritage

Une sous-classe hérite des caractéristiques de sa classe mère.

[ErreurMetier.java](../backend/src/main/java/com/emsi/playpass/exception/ErreurMetier.java#L5) · `ErreurMetier · constructeur`

```java
public class ErreurMetier extends RuntimeException {
```

Cette exception non contrôlée transporte un message, un champ et un code HTTP. Les entités du jeu ne forment pas une hiérarchie artificielle.

### Polymorphisme

Une variable d’un type général peut désigner un objet d’un type plus précis.

[ExportReglements.java](../backend/src/main/java/com/emsi/playpass/service/ExportReglements.java#L30) · `ExportReglements · generer`

```java
try (Writer w = new BufferedWriter(new OutputStreamWriter(sortie, StandardCharsets.UTF_8))) {
```

Le service appelle write sur Writer. À l’exécution, BufferedWriter traite ces écritures et délègue l’encodage à OutputStreamWriter.

### Interfaces

Une interface décrit des opérations à fournir.

[PartieRepository.java](../backend/src/main/java/com/emsi/playpass/repository/PartieRepository.java#L10) · `PartieRepository · verrouiller`

```java
public interface PartieRepository extends JpaRepository<Partie,Long> {
```

Spring Data crée une implémentation à l’exécution. Le service dépend du contrat de recherche et de verrouillage sans construire de requête JDBC lui-même.

### Classes abstraites

Une classe abstraite sert de type commun sans être instanciée directement.

[TempsConfig.java](../backend/src/main/java/com/emsi/playpass/config/TempsConfig.java#L10) · `TempsConfig · horloge`

```java
return Clock.system(ZoneId.of("Africa/Casablanca"));
```

Clock vient du JDK. Le bean retourne une implémentation système et les tests injectent une horloge contrôlée. Aucune classe abstraite métier déclarée par les étudiants.

### Collections

Une collection organise des objets en mémoire. Une table associative relie une clé à une valeur.

[PlanningService.java](../backend/src/main/java/com/emsi/playpass/service/PlanningService.java#L42) · `PlanningService · lire`

```java
Map<Long,Rangee> lignes = new LinkedHashMap<>();
```

Chaque poste est retrouvé par son identifiant. LinkedHashMap conserve l’ordre des activités et des noms déjà triés.

### Généricité

Un paramètre de type déclare la nature des valeurs manipulées.

[ReglementRepository.java](../backend/src/main/java/com/emsi/playpass/repository/ReglementRepository.java#L10) · `ReglementRepository · findByPartieId`

```java
Optional<Reglement> findByPartieId(long id);
```

Le compilateur connaît le type du reçu éventuel. Une absence se traite avec Optional au lieu d’un cast.

### Expressions lambda

Une lambda représente une fonction que l’on passe à une méthode.

[PosteService.java](../backend/src/main/java/com/emsi/playpass/service/PosteService.java#L42) · `PosteService · liste`

```java
.filter(p -> type == null || p.getType() == type)
```

Pour chaque poste, le prédicat accepte tous les types si aucun filtre n’est choisi, sinon uniquement le type demandé.

### Stream API

Un flux compose des transformations sur une suite de valeurs.

[RecettesService.java](../backend/src/main/java/com/emsi/playpass/service/RecettesService.java#L62) · `RecettesService · evolution`

```java
return IntStream.range(0,7).mapToObj(debut::plusDays)
```

Les indices de 0 à 6 deviennent sept dates, puis sept montants. Les jours absents du résultat SQL reçoivent zéro. Le flux est séquentiel.

### Gestion des exceptions

Une exception interrompt le traitement normal et peut être convertie en réponse cohérente.

[ApiErrors.java](../backend/src/main/java/com/emsi/playpass/exception/ApiErrors.java#L25) · `ApiErrors · metier`

```java
return erreur(e.code.value(), e.getMessage(), e.champ);
```

Le conseil global REST conserve le statut métier, par exemple 409 pour le second paiement. Une exception non contrôlée déclenche normalement le rollback Spring.

### Entrées et sorties

Les flux lisent ou écrivent des données.

[ExportReglements.java](../backend/src/main/java/com/emsi/playpass/service/ExportReglements.java#L29) · `ExportReglements · generer`

```java
var sortie = new ByteArrayOutputStream();
```

Le CSV est écrit en mémoire en UTF-8 dans un try-with-resources puis livré en octets. Le programme autonome de soutenance lit aussi les scripts SQL avec Files.readString.

### JSON et Jackson

Désérialiser reconstruit un objet depuis du JSON. Sérialiser produit du JSON depuis un objet.

[EncaissementController.java](../backend/src/main/java/com/emsi/playpass/controller/EncaissementController.java#L44) · `EncaissementController · encaisser`

```java
public EncaissementResponse encaisser(@Valid @RequestBody ReglementRequest demande) {
```

Spring MVC confie la conversion à Jackson. Le record de demande reçoit uniquement la partie et le mode. Le record de réponse contient le montant calculé par le serveur.

### JDBC

JDBC relie le code Java à une base relationnelle.

[RecettesService.java](../backend/src/main/java/com/emsi/playpass/service/RecettesService.java#L36) · `RecettesService · statistiques`

```java
return jdbc.queryForObject("""
```

JdbcTemplate exécute une requête paramétrée et transforme la ligne de totaux en record Recettes. Les montants sont lus par getBigDecimal.

### Maven

Maven résout les dépendances et orchestre la compilation, les tests et le paquet.

[pom.xml](../backend/pom.xml#L51) · `pom · cycle de construction`

```xml
<artifactId>spring-boot-maven-plugin</artifactId>
```

Le plugin produit le JAR exécutable. Le Wrapper fixe la distribution Maven. Les tests *IT se lancent séparément avec le paramètre -Dtest.

### JPA et Hibernate

JPA décrit le mapping entre objets et tables. Hibernate en assure ici l’exécution.

[Reglement.java](../backend/src/main/java/com/emsi/playpass/entity/Reglement.java#L16) · `Reglement · champ partie`

```java
@OneToOne(fetch=FetchType.LAZY, optional=false)
```

Le reçu référence une seule partie. La contrainte unique SQL complète le mapping et empêche une seconde ligne pour cette partie.

### Architecture MVC

Le contrôleur reçoit la requête, le modèle porte les données, la vue organise leur présentation.

[PlanningController.java](../backend/src/main/java/com/emsi/playpass/controller/PlanningController.java#L22) · `PlanningController · lire`

```java
return service.lire(date,typeActivite,posteId);
```

Spring MVC expose le modèle de lecture en JSON. La vue est déportée dans React, dans frontend/src/pages/Planning.jsx. Il n’y a pas de rendu de pages JSP côté serveur.

### Transactions

Une transaction regroupe des opérations qui valident ou annulent leurs effets ensemble.

[EncaissementService.java](../backend/src/main/java/com/emsi/playpass/service/EncaissementService.java#L35) · `EncaissementService · encaisser`

```java
@Transactional(isolation=Isolation.READ_COMMITTED)
```

La lecture verrouillée, la vérification et la sauvegarde du reçu ont lieu dans la même transaction. Le niveau d’isolation seul ne suffit pas à éviter le doublon.

### Injection de dépendances

Le conteneur fournit les collaborateurs à une classe.

[PosteService.java](../backend/src/main/java/com/emsi/playpass/service/PosteService.java#L22) · `PosteService · constructeur`

```java
public PosteService(PosteRepository repository, DisponibiliteService disponibilite) {
```

Spring injecte le repository et le service de disponibilité. Le constructeur rend visibles les dépendances nécessaires.

### API REST

Une ressource est accessible par une URL et une méthode HTTP.

[PlanningController.java](../backend/src/main/java/com/emsi/playpass/controller/PlanningController.java#L16) · `PlanningController · lire`

```java
@GetMapping("/api/planning")
```

GET consulte une journée sans modifier les données. Le contrôleur retourne un DTO et délègue les calculs au service.

### Synchronisation en base

Un verrou coordonne les accès concurrents à une même ressource.

[PartieRepository.java](../backend/src/main/java/com/emsi/playpass/repository/PartieRepository.java#L27) · `PartieRepository · verrouiller`

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
```

MariaDB sérialise les deux tentatives sur la ligne de partie. Cette protection fonctionne entre connexions. Aucun bloc synchronized ou wait/notify maison.

### Calcul décimal

BigDecimal représente les montants avec une précision décimale explicite.

[TarificationService.java](../backend/src/main/java/com/emsi/playpass/service/TarificationService.java#L16) · `TarificationService · calculer`

```java
.divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP);
```

Le nombre de secondes est multiplié par le tarif avant la division. Le seul arrondi monétaire intervient à la fin.

## Code de test uniquement

Les requêtes HTTP peuvent être concurrentes en production via le serveur web. PlayPass ne crée pas de pool de threads métier. Les exécuteurs explicites servent à reproduire les courses dans les tests MariaDB.

### Multithreading

Plusieurs fils d’exécution peuvent travailler en même temps.

[EncaissementMariaDbIT.java](../backend/src/test/java/com/emsi/playpass/EncaissementMariaDbIT.java#L50) · `EncaissementMariaDbIT · concurrenceEtRedemarrage`

```java
for (var mode : ModePaiement.values()) resultats.add(pool.submit(() -> {
```

Les deux tâches tentent de payer une partie identique avec deux modes différents. Les identifiants de connexion distincts sont vérifiés.

### ExecutorService

Un exécuteur prend en charge la création et la réutilisation des threads.

[EncaissementMariaDbIT.java](../backend/src/test/java/com/emsi/playpass/EncaissementMariaDbIT.java#L48) · `EncaissementMariaDbIT · concurrenceEtRedemarrage`

```java
try (var pool = Executors.newFixedThreadPool(2)) {
```

Le pool lance deux tâches. Les Future renvoient les codes observés et le try-with-resources ferme le pool.

### Synchronisation des tests

Une barrière attend qu’un nombre donné de tâches atteigne le même point.

[EncaissementMariaDbIT.java](../backend/src/test/java/com/emsi/playpass/EncaissementMariaDbIT.java#L46) · `EncaissementMariaDbIT · concurrenceEtRedemarrage`

```java
var barriere = new CyclicBarrier(2);
```

Chaque tâche démarre sa transaction et attend l’autre avant de tenter le règlement. Le délai maximal évite un test bloqué indéfiniment.

## Notions absentes ou à nuancer

- **Sérialisation native Java.** Elle consiste à écrire puis relire un graphe d’objets dans le format binaire du JDK. Aucun usage de ObjectOutputStream ou ObjectInputStream et aucun Serializable explicite dans les entités. Il n’existe donc aucun extrait applicatif de ce mécanisme. Voir la section Jackson pour le format effectivement échangé.
- **Héritage et abstraction.** ErreurMetier étend RuntimeException et les repositories étendent JpaRepository. Aucune hiérarchie de postes spécialisés, aucune classe abstraite définie dans le projet. Les types de jeu sont des valeurs de TypeActivite.
- **Concurrence.** Le serveur utilise transactions et verrous SQL. Les barrières, Future et pools de threads sont des outils de test.
