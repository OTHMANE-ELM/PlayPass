# Soutenance PlayPass en dix minutes

## Préparer la salle

Démarrer MariaDB dans XAMPP et préparer le JDK 21 selon le [guide Windows](GUIDE_INSTALLATION.md). Installer les dépendances et lancer Vite au préalable. Vérifier les ports 8080 et 5173. Arrêter son instance Spring sur 8080 avec Ctrl+C avant de changer de base. Ne pas interagir avec l’interface pendant le changement.

Depuis la racine, dans un nouveau PowerShell, avec un compte local autorisé à créer des bases, exécuter la commande suivante juste avant de présenter.

```powershell
java database/Soutenance.java
```

Le programme utilise localhost, le client C:\xampp\mysql\bin\mysql.exe et les variables MYSQL_EXE (chemin alternatif), DB_PORT, DB_USERNAME et DB_PASSWORD. Il crée **une nouvelle base à chaque exécution** nommée playpass_demo_ suivie de la date, de l’heure et d’un suffixe aléatoire. Il remplace le nom dans les scripts en mémoire, applique le schéma puis charge les postes et le fragment soutenance.sql.txt. Aucun lancement automatique. Les anciennes bases restent disponibles.

Copier et **exécuter la ligne entière** `$env:DB_NAME="playpass_demo_..."` affichée par le programme dans le même terminal. Ne pas saisir les points de suspension. Lancer ensuite ce bloc depuis la racine.

```powershell
if ($env:DB_NAME -notmatch '^playpass_demo_[0-9]{14}_[0-9a-f]{6}$') { throw "Base de démo manquante" }
$env:DB_HOST="localhost"
Set-Location backend
.\mvnw.cmd spring-boot:run
```

Recharger [le planning](http://localhost:5173/planning). Vérifier **11 postes**, dont Billard 05, la réservation de Rania et le transfert d’Omar avant de modifier quoi que ce soit. T désigne l’heure de Casablanca imprimée par le générateur. Les durées restantes diminuent dès T. Si la préparation prend trop de temps, arrêter Spring et régénérer le jeu. Près de minuit, consulter aussi le jour adjacent.

## Déroulé

| Temps | Manipulation | Résultat à commenter |
|---|---|---|
| 0–1 min | Tableau de bord, ouvrir Accueillir un groupe. Demander 60 minutes de billard pour deux joueurs. | Billard 05 vers T+30, Baby-foot 01 jusque T+20. Aucune réservation automatique. Fermer sans réserver. |
| 1–2 min | Postes de jeu, rechercher Billard 04 puis filtrer les PS5. | Billard 04 et PS5 03 hors service. Les deux consoles en service ont quatre et deux manettes. |
| 2–3 min | Planning, cliquer sur Billard 02 et demander 30 minutes de plus. Choisir le transfert vers Billard 05. | Mehdi arrive à T+45. Il reste 15 min sur place après T+30. Le transfert protège 30 min en violet. Montrer son annulation. |
| 3–4 min | Réservations, retrouver Nora et Adam puis filtrer le planning sur Baby-foot 03. | Nora est en attente. Adam est confirmé. Seule la confirmation bloque le jeu. Revenir à Maintenant et réinitialiser les filtres. |
| 4–5 min | Parties en cours, dès T+4, effectuer le transfert prévu d’Omar vers PS5 02. | Le gérant valide le déplacement. Le planning conserve le temps vécu sur PS5 01 puis affiche la suite sur PS5 02. |
| 5–6 min | Ouvrir le dépassement sur Billard 03. Clôturer, choisir le paiement différé puis démarrer la réservation de Rania. | L’avertissement disparaît après clôture. La partie remplace la portion utilisée de la réservation. |
| 6–7 min | Dans le planning, remonter jusqu’à Sara sur Billard 01, puis consulter demain. | 45 min jouées, puis 15 min encore réservées. Aya est prévue demain. |
| 7–8 min | Cliquer demain sur un espace libre de Billard 01. Créer et confirmer une réservation, modifier son horaire puis annuler. | Poste et date préremplis, bloc orange après confirmation, créneau libéré après annulation. |
| 8–9 min | Encaissement, choisir la partie terminée de Baby-foot 01. Encaisser en espèces. | 30 minutes à 20 MAD/h donnent 10 MAD. Le paiement quitte les impayés et entre dans les recettes du jour. |
| 9–10 min | Montrer l’historique, les graphiques sur plusieurs jours, l’export CSV puis GET /api/planning dans Swagger. | Distinguer date du paiement et fin du jeu. Expliquer les lectures groupées et la protection transactionnelle des écritures. |

Pour illustrer exactement 18 h 25 sans modifier l’horloge Windows, lancer `.\mvnw.cmd '-Dtest=PlanningTest' test` depuis backend. Les [diagrammes](DIAGRAMMES.md) et les [extraits Java](NOTIONS_JAVA.md) servent de support aux questions. Après la présentation, arrêter le backend de démonstration et reprendre le terminal habituel selon le guide Windows.
