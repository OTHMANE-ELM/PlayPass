# API REST de PlayPass

Base locale `http://localhost:8080/api`. Les requêtes avec corps utilisent `Content-Type: application/json`. [Tester dans Swagger UI](http://localhost:8080/swagger-ui/index.html).

| Méthode | Chemin | Succès | Résultat |
| --- | --- | --- | --- |
| GET | /health | 200 | Connexion à MariaDB vérifiée |
| GET | /postes | 200 | Tableau de postes, éventuellement vide |
| GET | /postes/{id} | 200 | Détail du poste |
| POST | /postes | 201 | Poste créé |
| PUT | /postes/{id} | 200 | Poste modifié |
| PATCH | /postes/{id}/etat | 200 | Poste après changement technique |
| DELETE | /postes/{id} | 204 | Réponse sans corps |
| GET | /postes/statistiques | 200 | Compteurs globaux |

## Recherche

Les paramètres facultatifs se combinent par ET. `type` accepte BILLARD, BABY_FOOT et PS5. `etatTechnique` accepte EN_SERVICE et HORS_SERVICE. `recherche` correspond à une partie du nom sans distinction de casse.

```powershell
$api = 'http://localhost:8080/api'
Invoke-RestMethod "$api/health"
Invoke-RestMethod "$api/postes?type=BILLARD&etatTechnique=HORS_SERVICE&recherche=04"
Invoke-RestMethod "$api/postes/statistiques"
```

## Création et remplacement

Exemple de corps pour POST ou PUT. Utiliser un nom libre. Le nom comporte au plus 100 caractères après normalisation, la description au plus 1 000. Le tarif est positif avec huit chiffres entiers et deux décimales au maximum.

```json
{
  "nom": "PS5 04",
  "type": "PS5",
  "tarifHoraire": 30.00,
  "etatTechnique": "EN_SERVICE",
  "nombreManettes": 4,
  "description": "Console avec quatre manettes"
}
```

Sans état fourni, la création utilise EN_SERVICE et la modification conserve l’état précédent. Une PS5 exige au moins une manette entière. Pour les autres types, omettre nombreManettes ou envoyer null. Quitter le type PS5 efface ce nombre.

Exemple de réponse pour un poste existant. L’identifiant, les dates locales et le statut sont en lecture seule.

```json
{
  "id": 4,
  "nom": "Billard 04",
  "type": "BILLARD",
  "tarifHoraire": 40.00,
  "etatTechnique": "HORS_SERVICE",
  "nombreManettes": null,
  "description": null,
  "dateCreation": "2026-12-16T19:36:21.962491",
  "dateModification": "2026-12-16T19:36:21.962491",
  "statut": "HORS_SERVICE"
}
```

## Changement d’état

Corps de PATCH /postes/{id}/etat pour remettre un poste en service.

```json
{"etatTechnique":"EN_SERVICE"}
```

## Statistiques et santé

Jeu de démonstration initial

```json
{"total":10,"libres":8,"reserves":0,"occupes":0,"horsService":2,"billards":4,"babyFoots":3,"ps5":3}
```

Connexion opérationnelle

```json
{"statut":"OK"}
```

## Erreurs

400 indique une saisie invalide, 404 une ressource absente, 409 un doublon ou une contrainte d’intégrité et 500 une erreur interne. Le champ champs peut être vide pour une erreur globale.

```json
{
  "code": 409,
  "message": "Un poste portant ce nom existe déjà.",
  "champs": {"nom": "Un poste portant ce nom existe déjà."}
}
```

## Réservations

Toutes les dates sont locales à Africa/Casablanca, au format ISO sans suffixe de fuseau. Les dates seules utilisent AAAA-MM-JJ. Un poste en partie est OCCUPE. Sans partie active, il est HORS_SERVICE si son état technique l’impose, sinon RESERVE pendant une confirmation active (début inclus, fin exclue), sinon LIBRE. La somme de libres, occupes, reserves et horsService donne total.

| Méthode | Chemin | Succès | Usage |
| --- | --- | --- | --- |
| GET | /reservations | 200 | Liste triée par début puis identifiant |
| GET | /reservations/{id} | 200 | Détail, version et dates d’audit |
| POST | /reservations | 201 | Demande en attente ou confirmation directe |
| PUT | /reservations/{id} | 200 | Remplacement des données en conservant le statut |
| PATCH | /reservations/{id}/confirmer | 200 | Confirmation après contrôle sous verrou |
| PATCH | /reservations/{id}/annuler | 200 | Annulation sans suppression |
| GET | /reservations/disponibilites | 200 | Tous les postes de l’activité et leurs motifs |
| GET | /reservations/statistiques | 200 | Compteurs de la date demandée ou du jour |

### Recherche et compteurs

La liste combine `date`, `typeActivite`, `posteId`, `statut`, `nomClient` et `telephoneClient`. Sans date, elle retourne toutes les journées. La recherche par nom est partielle et insensible à la casse. Rechercher le téléphone avec les chiffres sans séparateurs. Encoder le signe + en %2B dans une URL. Avec `prochaines=true`, la liste est limitée aux cinq prochaines confirmations strictement futures. Les statistiques acceptent `date` et incluent toutes les réservations intersectant la journée, y compris après minuit.

```powershell
$api = 'http://localhost:8080/api'
$jour = (Get-Date).AddDays(3).ToString('yyyy-MM-dd')
Invoke-RestMethod "$api/reservations?date=$jour&typeActivite=BILLARD&statut=CONFIRMEE&nomClient=Sara"
Invoke-RestMethod "$api/reservations/statistiques?date=$jour"
Invoke-RestMethod "$api/reservations/disponibilites?typeActivite=PS5&dateHeureDebut=${jour}T18:00:00&dureeMinutes=60&nombreJoueurs=4"
```

Exemple de statistiques pour la journée du scénario Amine, Sara et Yassine

```json
{"total":3,"confirmees":2,"enAttente":0,"annulees":1}
```

Les quatre paramètres de disponibilité de l’exemple sont obligatoires. En modification, ajouter `reservationId` pour exclure la réservation actuelle. Exemple d’élément de la réponse

```json
{"posteId":9,"nomPoste":"PS5 02","nombreManettes":2,"disponible":false,"motif":"Cette console dispose de 2 manettes. Vous ne pouvez pas réserver pour 4 joueurs simultanés."}
```

### Création et modification

Exemple à adapter avec une date future et un identifiant de poste en service.

```json
{
  "nomClient":"Amine",
  "telephoneClient":"0612345678",
  "posteId":2,
  "dateHeureDebut":"2030-06-10T18:00:00",
  "dureeMinutes":60,
  "nombreJoueurs":2,
  "commentaire":"Près de l’entrée",
  "statut":"CONFIRMEE"
}
```

Le nom est obligatoire et limité à 120 caractères. Téléphone et commentaire sont facultatifs. Le commentaire accepte 1 000 caractères. Les nombres de joueurs et de minutes sont entiers et strictement positifs. Seules les PS5 sont limitées par le nombre de manettes. Le serveur calcule la fin. Une demande sans statut est enregistrée EN_ATTENTE. ANNULEE est interdit à la création.

Exemple de réponse

```json
{
  "id":12,"version":0,"nomClient":"Amine","telephoneClient":"0612345678",
  "posteId":2,"nomPoste":"Billard 02","typeActivite":"BILLARD",
  "dateHeureDebut":"2030-06-10T18:00:00","dateHeureFin":"2030-06-10T19:00:00",
  "dureeMinutes":60,"nombreJoueurs":2,"statut":"CONFIRMEE","passee":false,"partieDemarree":false,"demarrable":false,
  "commentaire":"Près de l’entrée","dateCreation":"2030-06-09T12:00:00",
  "dateModification":"2030-06-09T12:00:00","dateAnnulation":null
}
```

PUT reprend les champs de création avec la version lue et sans changement de statut. Les deux PATCH s’envoient sans corps, par exemple `PATCH /reservations/12/annuler?version=0`. Le paramètre version est facultatif mais recommandé pour détecter les fiches périmées. Une confirmation répétée ne crée pas de ligne supplémentaire. Une fiche annulée ou passée reste consultable en lecture seule.

### Refus métier

- **400** pour une saisie invalide, une date passée, trop de joueurs sur PS5 ou une transition par PUT.
- **404** pour une réservation ou un poste absent.
- **409** pour un créneau pris, un poste hors service, une version périmée ou une réservation en lecture seule. Le client conserve le formulaire et recharge les disponibilités.
- **409** aussi si un poste lié à un historique est supprimé ou si une modification technique est incompatible avec une confirmation non terminée.

Aucune route DELETE n’est exposée pour les réservations.

## Parties

Les chemins ci-dessous sont relatifs à `/api`. Toutes les écritures renvoient une partie. Une partie terminée reste dans l’historique.

| Méthode | Chemin | Succès | Usage |
| --- | --- | --- | --- |
| POST | /parties | 201 | Démarrage immédiat sans réservation |
| POST | /parties/reservation/{id} | 201 | Démarrage depuis la réservation indiquée, sans corps |
| GET | /parties | 200 | Liste par début décroissant, filtre facultatif statut=EN_COURS ou statut=TERMINEE |
| GET | /parties/{id} | 200 | Détail d’une partie |
| PATCH | /parties/{id}/cloturer | 200 | Clôture sans corps, conserve la première heure de fin |

### Démarrage direct

```json
{"posteId":2,"nombreJoueurs":2,"dureeMinutes":20}
```

Les deux nombres doivent être des entiers positifs. Le serveur fixe le début, la fin prévue, le tarif et le statut. Toute intersection avec une confirmation bloque le démarrage. Une partie de 17 h à 17 h 20 reste compatible avec une réservation à 17 h 20.

### Démarrage depuis une réservation

Les réponses de réservation contiennent `partieDemarree` et `demarrable`. Le premier indique qu’une partie a déjà été lancée, même si elle est terminée. Le second signale une réservation confirmée, inutilisée, dont le créneau est en cours. Le serveur revérifie l’occupation et les conditions techniques lors du POST. Pour un début tardif, la fin prévue reste inchangée.

Exemple de réponse à 18 h 25

```json
{
  "id":7,"posteId":2,"nomPoste":"Billard 02","activite":"BILLARD",
  "reservationId":12,"nomClient":"Amine","nombreJoueurs":2,"tarifHoraire":40.00,
  "debutReel":"2030-06-10T18:05:00","finPrevue":"2030-06-10T18:30:00",
  "finReelle":null,"statut":"EN_COURS","dureeReelleSecondes":null,
  "heureServeur":"2030-06-10T18:25:00","finImminente":true,
  "depassement":false,"conflitReservation":false
}
```

Les dates sont des heures civiles de Casablanca. Pour un démarrage direct, reservationId et nomClient sont nuls. La durée réelle est exprimée en secondes entières à la clôture. Une nouvelle demande de clôture ne change ni la durée ni la fin réelle.

- **400** pour des champs invalides, manquants ou imposés par le client hors contrat.
- **404** pour un poste, une partie ou une réservation introuvable.
- **409** pour une incompatibilité métier, par exemple une partie active, une réservation déjà utilisée, une PS5 sans assez de manettes ou un créneau incompatible.

Tant qu’une partie est active, une demande de réservation peut débuter à partir de la fin prévue. Lorsque cette échéance est atteinte sans clôture, toute nouvelle demande sur le poste est bloquée. Les confirmations existantes sont maintenues. Si une confirmation commence, conflitReservation passe à true et le poste reste OCCUPE.

## Prolongations et transferts

Les chemins ci-dessous suivent `/api/parties/{id}`. Les heures sont locales à Casablanca. Toutes les opérations réussies répondent HTTP 200.

| Méthode | Chemin | Résultat |
|---|---|---|
| GET | `/propositions?minutes=30` | Options calculées sans blocage |
| GET | `/decisions` | Journal de la plus récente à la plus ancienne |
| POST | `/decisions` | Partie actualisée après décision |
| PATCH | `/transferts/{transfertId}/effectuer` | Partie déplacée après contrôle de la destination |
| PATCH | `/transferts/{transfertId}/annuler` | Partie sur la source, destination libérée |

### Exemple à 18 h 25

Extrait illustratif pour une fin prévue à 18 h 30 et une réservation à 18 h 45. Les identifiants dépendent des données.

```json
{
  "revision": "0",
  "minutesDemandees": 30,
  "minutesSurPlace": 15,
  "motif": "Une réservation confirmée limite ce créneau.",
  "options": [
    {"posteId":2,"nomPoste":"Billard 02","surPlace":true,"debut":"2030-06-10T18:30:00","fin":"2030-06-10T18:45:00","minutes":15},
    {"posteId":1,"nomPoste":"Billard 01","surPlace":false,"debut":"2030-06-10T18:30:00","fin":"2030-06-10T19:00:00","minutes":30}
  ]
}
```

Envoyer au POST la révision opaque reçue et les valeurs de l’option retenue. Pour rester sur place, envoyer le corps suivant.

```json
{"choix":"PROLONGER","revision":"0","posteId":2,"minutesDemandees":30,"minutes":15}
```

Pour choisir le transfert dans un essai indépendant, envoyer ce corps.

```json
{"choix":"PROLONGER","revision":"0","posteId":1,"minutesDemandees":30,"minutes":30}
```

Dans les cinq dernières minutes, `{"choix":"REPORTER","revision":"0"}` ou `{"choix":"TERMINER","revision":"0"}` maintiennent la fin prévue. La clôture reste manuelle. Reprendre la nouvelle `revision` de la partie pour toute décision suivante.

La partie expose sa dernière `decision` (initialement nulle). Pour les PATCH sans corps, utiliser `decision.id` comme `transfertId`. Le type passe de `TRANSFERT_PREVU` à `TRANSFERT_EFFECTUE` ou `TRANSFERT_ANNULE`. Le journal conserve la source, la destination, la fin initiale, le créneau, les dates de décision et de traitement.

Le serveur recalcule le début à la confirmation selon la plus tardive des deux heures, fin prévue ou heure serveur. La durée sur place est entière et plafonnée à la demande. Les créneaux sont semi-ouverts, donc deux créneaux consécutifs sont autorisés. Après confirmation, le retard ne décale jamais la fin du transfert. La clôture annule tout transfert en attente.

Une durée invalide entraîne un **400**, une partie introuvable un **404**. Un **409** indique notamment une révision périmée, un conflit de disponibilité ou une exécution impossible. Afficher le message, recharger la partie, annuler le transfert s’il reste prévu et inutilisable, puis consulter à nouveau les propositions. Le recalcul après une réservation concurrente a été vérifié sous Chrome.

## Accueil et suggestions

`GET /api/suggestions?typeActivite=BILLARD&nombreJoueurs=2&dureeMinutes=60` est une lecture seule. Les trois paramètres sont obligatoires. `typeActivite` accepte `BILLARD`, `BABY_FOOT` ou `PS5`. Les deux nombres doivent être des entiers strictement positifs. Une saisie invalide produit une réponse HTTP 400.

Exemple de réponse HTTP 200 à 18 h, heure de Casablanca.

```json
{
  "heureServeur": "2030-06-10T18:00:00",
  "horizonHeures": 24,
  "principale": {
    "posteId": 2, "nomPoste": "Billard 02", "typeActivite": "BILLARD",
    "dateHeureDebut": "2030-06-10T18:30:00", "dateHeureFin": "2030-06-10T19:30:00",
    "dureeMinutes": 60, "attenteMinutes": 30, "estimee": true
  },
  "alternative": {
    "posteId": 3, "nomPoste": "Baby-foot 01", "typeActivite": "BABY_FOOT",
    "dateHeureDebut": "2030-06-10T18:00:00", "dateHeureFin": "2030-06-10T18:20:00",
    "dureeMinutes": 20, "attenteMinutes": 0, "estimee": false
  }
}
```

- Le créneau complet doit tenir dans l’horizon glissant configuré par `playpass.suggestions.horizon-heures` (entier positif, 24 par défaut). Les intervalles sont semi-ouverts. Seules les réservations confirmées et les destinations de transferts prévus bloquent leur intervalle.
- Une partie en cours décale la recherche à sa fin prévue actualisée et rend la disponibilité estimée. Une partie en dépassement exclut le poste. Les contraintes de service et de manettes s’appliquent aux deux options.
- Le début le plus proche est prioritaire. L’attente est arrondie à la minute supérieure. Zéro indique un départ immédiat. L’alternative maximise les minutes entières libres jusqu’au début principal. À égalité, le plus petit identifiant de poste l’emporte.
- Sans créneau complet, les deux options valent `null`. Sans attente ou sans autre activité compatible, seule `alternative` vaut `null` si le créneau principal existe.
- Chaque action est indépendante. Le formulaire envoie `POST /api/parties` pour jouer immédiatement ou `POST /api/reservations` pour réserver. Conserver la date exacte, y compris ses fractions de seconde. En cas de conflit HTTP 409, relancer la recherche.

Le scénario horaire a été vérifié par MockMvc avec une horloge fixe. Le parcours Chrome sur MariaDB isolée a vérifié les deux validations, le refus concurrent et le recalcul. La réponse décrit l’état au moment de la recherche et ne garantit aucune disponibilité ultérieure.

## Encaissement et statistiques

Tous les chemins suivent `/api/encaissements`. Les dates civiles suivent Africa/Casablanca, les dates simples le format `AAAA-MM-JJ`. Tous les montants sont en MAD.

| Méthode | Chemin relatif | Succès | Contrat |
|---|---|---|---|
| GET | racine | 200 | Historique des règlements, plus récent en premier |
| GET | `/en-attente` | 200 | Parties terminées sans règlement, toutes dates |
| GET | `/parties/{partieId}` | 200 | Détail financier, y compris pour une partie en cours |
| POST | racine | 201 | Enregistrer un règlement intégral, retourner le reçu |
| GET | `/statistiques` | 200 | Recettes de la journée et solde impayé global |
| GET | `/evolution` | 200 | Sept couples date et montant, ordre chronologique |
| GET | `/par-activite` | 200 | Montant de chaque activité du jour, zéro compris |
| GET | `/export` | 200 | Pièce jointe CSV UTF-8 avec les filtres de l’historique |

### Enregistrer un paiement

Le POST accepte uniquement les deux champs ci-dessous. Le mode vaut `ESPECES` ou `CARTE_BANCAIRE`. Le gérant constate manuellement le paiement. Aucune transaction bancaire n’est déclenchée.

```json
{"partieId":12,"modePaiement":"ESPECES"}
```

Exemple de réponse pour un billard réglé à la clôture.

```json
{
  "partieId":12, "posteId":1, "nomPoste":"Billard 01", "activite":"BILLARD",
  "nomClient":null, "nombreJoueurs":2,
  "debutReel":"2030-06-10T18:00:00", "finReelle":"2030-06-10T18:45:00",
  "dureeReelleSecondes":2700, "tarifHoraire":40.00, "montant":30.00,
  "statutPaiement":"PAYE", "reglementId":5,
  "reference":"PP-1FA358171B3343E69C20C06BDE9032DC",
  "modePaiement":"ESPECES", "datePaiement":"2030-06-10T18:45:00"
}
```

Les deux listes contiennent le même DTO. Les données du règlement sont nulles avant encaissement. Les réponses de `/api/parties` exposent aussi `montant` et `statutPaiement`. Les deux sont nuls pendant le jeu. La clôture fixe le montant et donne `EN_ATTENTE`. Seul un règlement fait passer à `PAYE`. Une ancienne partie terminée dont le montant est nul doit être vérifiée avant tout paiement.

- **400** pour un mode invalide, un montant imposé, un paramètre mal formé ou des dates inversées.
- **404** pour une partie inconnue.
- **409** si la partie est active, incomplète ou déjà réglée. En cas de réponse réseau incertaine, relire le détail avant toute nouvelle tentative.

### Recherche et export

Les paramètres facultatifs se combinent par intersection. `dateDebut` et `dateFin` incluent les journées entières de paiement. `activite` est l’activité initiale, `posteId` le poste final, `modePaiement` le mode du reçu. `nomClient` et `reference` recherchent une sous-chaîne sans distinction de casse.

Exemple de requête filtrée, également valable avec `/export` avant le point d’interrogation.

```http
GET /api/encaissements?dateDebut=2030-06-01&dateFin=2030-06-10&activite=BILLARD&posteId=1&modePaiement=ESPECES&nomClient=Ali&reference=PP-
```

Le CSV comporte huit colonnes, une marque UTF-8, des points-virgules, des décimales à virgule et des durées en secondes. Les champs textuels sont protégés contre les formules. Aucun nom ou numéro de téléphone de client n’est exporté.

### Journées comptables

Les trois routes statistiques acceptent `date`, par défaut aujourd’hui. L’évolution commence six jours avant la date choisie et la comprend. Les recettes dépendent de la date effective de paiement. Le solde et le nombre d’impayés sont toujours actuels, même pour une date passée. Les dossiers incomplets sont comptés dans `partiesImpayees` et `aVerifier`, mais exclus de la somme.

```json
{"date":"2030-06-10","totalEncaisse":60.00,"resteAEncaisser":10.00,
 "partiesPayees":2,"partiesImpayees":1,"aVerifier":0,"especes":30.00,"carteBancaire":30.00}
```

## Planning de la salle

`GET /api/planning?date=2026-12-17&typeActivite=BILLARD&posteId=2`

Lecture sans effet sur les occupations. Les trois paramètres sont facultatifs et cumulatifs. Sans date, le serveur choisit aujourd’hui à Casablanca. Date ISO entre les années 1000 et 9998, type parmi BILLARD, BABY_FOOT et PS5, posteId entier strictement positif. Une valeur invalide donne HTTP 400. Un filtre sans résultat donne HTTP 200 avec une liste vide. La recherche par nom et le filtre d’événements sont locaux à React.

Exemple de réponse pour un poste sans événement.

```json
{
  "date": "2026-12-17",
  "heureServeur": "2026-12-17T18:25:00",
  "postes": [{
    "posteId": 2, "nomPoste": "Billard 02", "typeActivite": "BILLARD",
    "etatTechnique": "EN_SERVICE", "estimeeApres": null,
    "liberationInconnue": false, "evenements": []
  }]
}
```

Chaque entrée de `evenements` décrit une portion visible.

| Champs | Signification |
|---|---|
| id, type, partieId, reservationId | Identifiant de la source RESERVATION, PARTIE ou TRANSFERT. Les liens absents valent null. Un identifiant peut apparaître dans plusieurs segments. |
| debut, fin | Intervalle local [début, fin[ borné aux deux minuits. La fin peut correspondre à 00 h du lendemain. |
| debutInitial, finPrevue, finReelle | Horaires d’origine et sortie effective du segment si connue. Pour un transfert, finReelle indique le traitement effectif. |
| nomClient, nombreJoueurs | Client si connu et taille du groupe. |
| statut | CONFIRMEE, EN_COURS, TERMINEE, DEPASSEMENT, TRANSFERT_PREVU ou TRANSFERT_EFFECTUE. |
| finImminente, conflit, precision | Alerte des cinq dernières minutes, risque sur une réservation et explication éventuelle du chevauchement ou du déplacement. |

L’état technique est celui de la consultation. Une date dans estimeeApres signale une libération conditionnelle. Avec liberationInconnue, la fin du bloc visible ne rend pas le poste disponible. Les validations des opérations d’origine restent obligatoires.

## Encaissement groupé

**POST /api/encaissements/groupe** en JSON. Exemple de sélection manuelle.

```json
{"partieIds":[18,17],"modePaiement":"CARTE_BANCAIRE","totalAttendu":2.00}
```

La liste doit être non vide, sans doublons et contenir uniquement des identifiants positifs. Le mode commun est ESPECES ou CARTE_BANCAIRE. Le total affiché sert à vérifier le consentement du gérant. Le serveur verrouille les parties par identifiant croissant, vérifie les clôtures du jour à Casablanca et additionne les montants recalculés et comparés aux montants figés. HTTP 201 renvoie par exemple `{"nombre":2,"total":2.00}`. Chaque partie a son propre reçu.

HTTP 400 en cas de saisie invalide, 404 pour une partie absente, 409 en cas de paiement concurrent, de partie active, de clôture hors journée ou de montant incohérent. Aucun règlement du groupe ne subsiste en cas d’échec. Relire **GET /api/encaissements/en-attente** et **GET /api/encaissements/statistiques** avant une nouvelle sélection.

### Inventaire vérifié dans OpenAPI le 17 décembre 2026

| Racine sous /api | Opérations |
|---|---:|
| health | 1 |
| postes | 7 |
| reservations | 8 |
| parties | 10 |
| suggestions | 1 |
| planning | 1 |
| encaissements | 9 |

Les 37 opérations et les schémas des corps sont consultables dans [Swagger UI](http://localhost:8080/swagger-ui/index.html) et [OpenAPI](http://localhost:8080/v3/api-docs).
