# Installer PlayPass sur Windows

Ouvrir PowerShell à la racine du projet. Pour une soutenance, suivre les étapes 1 et 2 puis le [guide de démonstration](GUIDE_DEMONSTRATION.md). La base du gérant peut rester fermée à toute écriture.

## 1. Préparer les outils

Installer un JDK 21 complet avec javac, Node.js avec npm et XAMPP avec MariaDB. Versions utilisées ici, Node 26.15.0, npm 11.21.3 et MariaDB 10.4.32. Adapter le chemin du JDK dans chaque terminal Java.

```powershell
$env:JAVA_HOME="C:\Program Files\Java\jdk-21"
$env:Path="$env:JAVA_HOME\bin;$env:Path"
java -version
javac -version
node -v
npm.cmd -v
Set-Location backend
.\mvnw.cmd -v
Set-Location ..
```

Le Wrapper télécharge Maven 3.9.14. Conserver le dossier caché backend/.mvn et le fichier frontend/package-lock.json. Prévoir Internet pour les dépendances.

## 2. Démarrer les services locaux

Dans XAMPP, démarrer MySQL. Apache sert uniquement à [phpMyAdmin](http://localhost/phpmyadmin/). Vérifier les ports avant chaque démarrage.

```powershell
Get-NetTCPConnection -LocalPort 3306,8080,5173 -State Listen -ErrorAction SilentlyContinue |
  Select-Object LocalAddress,LocalPort,OwningProcess
```

3306 doit appartenir à MariaDB. Identifier un processus par `Get-Process -Id <PID>` en remplaçant le numéro. Réutiliser un serveur correct ou arrêter sa propre instance avec Ctrl+C dans son terminal. Libérer 5173 pour l’origine CORS. Pour déplacer uniquement Spring, utiliser `.\mvnw.cmd spring-boot:run '-Dspring-boot.run.arguments=--server.port=18087'` et définir `$env:VITE_API_URL="http://localhost:18087/api"` avant de démarrer Vite.

## 3. Créer une base de travail vide

Sur une installation en partie 6, passer directement à l’étape 4. Pour une mise à niveau antérieure, sauvegarder la base avant de compléter les migrations manquantes, serveur Spring arrêté. Dans phpMyAdmin, importer en UTF-8 dans cet ordre.

1. Au niveau du serveur, `database/init.sql` crée et sélectionne playpass_db.
2. Sélectionner **playpass_db** dans la colonne de gauche. Importer `database/02_reservations.sql`.
3. Dans cette même base, importer `database/03_parties.sql`.
4. Importer `database/04_prolongations.sql`.
5. Importer `database/06_encaissements.sql`. Vérifier les éventuelles anomalies historiques signalées. Les parties 5 et 7 ne nécessitent aucun script.

Ne pas importer demo.sql dans la base du gérant. Il sélectionne explicitement playpass_db et ajoute dix postes. Le générateur isolé réécrit ce nom. Ne jamais importer directement soutenance.sql.txt.

## 4. Lancer Spring Boot

La configuration locale par défaut utilise DB_HOST=localhost, DB_PORT=3306, DB_NAME=playpass_db, DB_USERNAME=root et un DB_PASSWORD vide. Adapter ces variables dans le terminal du backend si le compte diffère. Ne pas stocker de secret dans Git. Pour un compte protégé, utiliser par exemple la commande suivante.

```powershell
$env:DB_PASSWORD=(Get-Credential -UserName root -Message "MariaDB").GetNetworkCredential().Password
```

Depuis la racine, vérifier la cible choisie puis démarrer.

```powershell
$env:DB_NAME
Set-Location backend
.\mvnw.cmd spring-boot:run
```

Vérifier [la santé](http://localhost:8080/api/health) avec statut OK, [Swagger UI](http://localhost:8080/swagger-ui/index.html) et [le planning](http://localhost:8080/api/planning). L’application écoute en local et ne comporte pas d’authentification.

## 5. Lancer React

Dans un second terminal à la racine, exécuter ce qui suit.

```powershell
Set-Location frontend
npm.cmd ci
npm.cmd run dev
```

Ouvrir [PlayPass](http://localhost:5173/) puis [Planning](http://localhost:5173/planning). Utiliser localhost pour l’origine autorisée. Le réglage public VITE_API_URL vaut par défaut http://localhost:8080/api. Pour le modifier durablement, copier frontend/.env.example vers frontend/.env et relancer Vite. Aucune donnée confidentielle dans les variables VITE.

## 6. Vérifier et dépanner

- Si Java est incompatible, comparer la JVM de mvnw -v avec JAVA_HOME. Une erreur de schéma Hibernate indique souvent une migration manquante ou une mauvaise base. Le mode validate ne crée aucune table.
- Si la connexion échoue, vérifier le service MySQL, son port, le compte, ses droits et le nom de la base dans le terminal Spring. Vérifier ensuite le lien de santé avant de relancer Vite. Utiliser npm.cmd si PowerShell refuse npm.ps1.
- Compiler séparément pour limiter la mémoire. Depuis backend, exécuter `.\mvnw.cmd clean test` puis `.\mvnw.cmd clean package`. Pour MariaDB, préparer exclusivement **playpass_resa_test_261216** selon les [instructions du README](../README.md) puis exécuter `.\mvnw.cmd '-Dtest=*IT' test` sur le serveur local 3306. Depuis frontend, exécuter `npm.cmd run lint` puis `npm.cmd run build`.
- Pour revenir à la base habituelle après une démonstration, arrêter Spring et ouvrir un terminal neuf avec les paramètres habituels. Vérifier DB_NAME avant toute opération.
