# FlopBox
### Tamer Abou Karroum
### 26/03/2026

# Introduction

FlopBox est un API Rest qui permet de faire la gestion de credentials de connexion a des serveurs FTP, et permet de faire tout les operations basiques FTP comme upload, download, delete, rename et list.
Il permet aussi de changer de serveur rapidement, et permet de rechercher des fichiers sur plusieurs serveurs en même temps. The API acts as a proxy between the client and the FTP servers, and also credentials management tool, since every registered user has their own information stored.

## Instructions de compilation

Pour compiler le programme, assurez-vous d’avoir Maven installé, puis exécutez la commande suivante dans le répertoire du projet (là où se trouve le fichier `pom.xml`) :

```bash
mvn clean package
```

Cela générera un fichier jar dans le répertoire `target/`.

## Lancer le serveur

Pour lancer le serveur, utilisez la commande suivante :

`java -jar FlopBox-0.0.1-SNAPSHOT.jar`

## Utilisation de l'API

L'API est accessible à l'adresse `http://localhost:8080/`. Vous pouvez utiliser des outils comme Postman ou curl pour interagir avec les endpoints de l'API. 

La documentation des endpoints est a : `http://localhost:8080/swagger-ui/index.html`

## Architecture 

![img.png](img.png)

## UserService.java :

Ce service gère les opérations liées aux utilisateurs, telles que l'inscription, la connexion, et la gestion des informations de l'utilisateur.
Pour la simplicité, il acte aussi comme user repository, stockant les utilisateurs dans une map en mémoire. Il utilise BCrypt pour le hachage des mots de passe, assurant ainsi la sécurité des informations d'identification.
Il utilise une one-way hashing, donc les mots de passe ne peuvent pas être récupérés, mais seulement vérifiés lors de la connexion. La service maintient un fichier "users.json", qui est mis a jour a chaque fois que la map des utilisateurs est modifiée, assurant ainsi la persistance des données.
Au demarrage de l'application, le service charge les utilisateurs depuis ce fichier pour restaurer l'état précédent. 

La strucutre du fichier json est la suivante :
```json
{
  "username": "hashed_password",
  "user2": "hashed_password2"
}
```

Le service expose les méthodes suivantes :

- `public void loadFromDisk()` : Charge les utilisateurs depuis le fichier "users.json" au démarrage de l'application ou durant les tests.
- `public void register(LogInDetails login)`: Cheque si le nom d'utilisateur existe déjà, et si ce n'est pas le cas, hache le mot de passe et l'ajoute à la map des utilisateurs, puis sauvegarde les données sur le disque.
- `public boolean validateCredentials(LogInDetails login)`: Vérifie si les informations d'identification fournies sont valides en comparant le mot de passe haché stocké avec le mot de passe fourni par l'utilisateur.

## TokenService.java :

Ce service gère la création et la validation des tokens d'authentification. Il utilise une map en mémoire pour stocker les tokens associés aux utilisateurs qui expire par defaut apres 30 minutes.
Il gère deux map différents, une pour les temps d'expiration des tokens, et l'autre pour l'association token - utilisateur.

Ce service a une routine qui s'execute chaque minute (avec l'annotation `@Scheduled(cron = "0 * * * * *")` ) pour vérifier les tokens expirés et les révoquer automatiquement, assurant ainsi que les tokens ne restent pas valides indéfiniment.

Il expose les méthodes suivantes :

- `public String createToken(String username)` : Génère un token unique pour l'utilisateur spécifié et le stocke dans la map.
- `public String getUsernameForToken(String token)` : Récupère le nom d'utilisateur associé à un token donné.
- `public void revoke(String token)` : Révoque un token en le supprimant de la map.

## ServerService.java :

Ce service gère les serveurs FTP enregistrés par utilisateur (CRUD), la persistance sur disque, et la recherche d’un fichier/dossier sur plusieurs serveurs.
Chaque utilisateur possède sa propre liste de serveurs stockée en mémoire dans une Map.


Le service maintient un fichier `servers.json` qui est mis à jour à chaque modification d'un serveur.
Au démarrage (ou pendant les tests), `loadFromDisk()` recharge ce fichier pour restaurer l'état.

La structure du JSON est la suivante (par utilisateur) :

```json
{
  "alice": [
    { "alias": "home", "address": "127.0.0.1", "port": 21, "username": "ftpUser", "password": "enc:gcm:..." }
  ],
  "bob": [
    { "alias": "school", "address": "ftp.example.com", "port": 21, "username": "bob", "password": "enc:gcm:..." }
  ]
}
```

### Sécurité des mots de passe 

Contrairement à `UserService` (hash one-way), ici le mot de passe FTP doit être récupérable pour se connecter au serveur FTP.
Le service chiffre donc les mots de passe **à la sauvegarde** et les déchiffre **au chargement** :

- Format stocké : `enc:gcm:<base64(iv)>:<base64(ciphertext)>`
- Algorithme : `AES-GCM` (IV de 12 bytes, tag 128 bits)
- La clé symétrique AES est fournie par la propriété Spring : `flopbox.server-password-key` (base64).

Ainsi :
- En mémoire, `Server.password` reste en clair (utilisable pour login FTP).
- Sur disque, `password` est chiffré.

### Recherche multi-serveurs (lookup)

Le service peut parcourir récursivement chaque serveur FTP d’une liste donnée afin de trouver un nom de fichier/dossier exact.
Pour cela, il utilise `FtpClientProvider` (wrapper autour de `FTPClient`) pour:
- se connecter + login,
- parcourir `"/"` et ses sous-répertoires,
- construire des résultats sous forme de chemins préfixés par l’alias du serveur.

Le résultat d’un match est ajouté comme :
- `{alias}/files/<path>` si c’est un fichier
- `{alias}/folders/<path>` si c’est un dossier


Les methodes exposées par `ServerService` sont les suivantes :

- `public void loadFromDisk()` : Charge `servers.json`, puis déchiffre tous les `password` qui commencent par `enc:gcm:`.
- `public List<Server> listForUser(String username)` : Retourne tous les serveurs enregistrés pour un utilisateur.
- `public void addServerForUser(String username, Server s)` : Ajoute un serveur pour l’utilisateur (alias unique par user) puis sauvegarde.
- `public boolean deleteByAliasForUser(String username, String alias)` : Supprime le serveur par alias et sauvegarde si suppression.
- `public void updateServerForUser(String username, Server s)` : Remplace/ajoute l’entrée portant le même alias puis sauvegarde.
- `public List<Server> findByAliasForUser(String username, String alias)` : Retourne la/les entrées ayant cet alias (normalement une seule).
- `public List<String> findFilesFromServers(List<Server> servers, String filename)` : Pour chaque serveur fourni, se connecte puis cherche récursivement `filename`, et retourne la liste des occurrences trouvées (préfixées par alias/type).

## FolderService.java :

Ce service gère les opérations FTP liées aux **dossiers** (list, création, renommage, suppression).
Il utilise `FtpClientProvider` (wrapper autour de `FTPClient`) afin d’ouvrir une connexion FTP pour chaque appel, s’authentifier avec les credentials du `Server`, exécuter la commande, puis se déconnecter proprement dans un `finally` (via `disconnectQuietly`).

### Représentation du listing

`listFolder` retourne un JSON “stringifié” (pas un objet Java) de la forme :

```json
{
  "content": [
    {
      "name": "subdir",
      "type": "dir",
      "size": 0,
      "user": "",
      "group": "",
      "modified": "2026-03-26T12:34:56Z",
      "link": "",
      "permissions": {
        "user": "rwx",
        "group": "r-x",
        "world": "r-x"
      }
    },
    {
      "name": "file.txt",
      "type": "file",
      "size": 1234,
      "user": "",
      "group": "",
      "modified": "2026-03-26T12:35:10Z",
      "link": "",
      "permissions": {
        "user": "rw-",
        "group": "r--",
        "world": "r--"
      }
    }
  ]
}
```


### Méthodes exposées

- `public String listFolder(Server server, String path)` :
  Se connecte au serveur FTP puis liste `path` via `ftp.listFiles(path)`, et renvoie le JSON `{ "content": [...] }`.
- `public boolean makeFolder(Server server, String path)` :
  Crée un dossier sur le serveur FTP avec `ftp.makeDirectory(path)`.
- `public boolean renameFolder(Server server, String oldPath, String newPath)` :
  Renomme/déplace un dossier (ou chemin) via `ftp.rename(oldPath, newPath)`.
- `public boolean deleteFolder(Server server, String path)` :
  Supprime un dossier via (non recursive)  `ftp.removeDirectory(path)`.

## FileService.java :

Ce service gère les opérations FTP liées aux **fichiers** (download/get, upload, rename, delete).
Comme les autres services FTP, il s’appuie sur `FtpClientProvider` pour établir une connexion et s’authentifier à chaque appel, puis garantit la fermeture de la connexion avec `disconnectQuietly(ftp)` dans un `finally`.

### Détails sur le download (getFile)

`getFile` retourne un objet `File` (modèle interne) contenant :
- `InputStream` du contenu (stream FTP),
- `contentLength` (taille du fichier),
- `filename` (extrait depuis le chemin),
- `contentType` (déduit via `URLConnection.guessContentTypeFromName`, optionnel).

Notes :
- La taille est récupérée via `ftp.getSize(path)` (convertie en `long`).
- Si `ftp.retrieveFileStream(path)` retourne `null`, la méthode retourne `null`.
- Le nom de fichier est déduit du `path` (si `path` vide ou finit par `/`, le nom par défaut est `"file"`).

### Méthodes exposées

- `public File getFile(Server server, String path)` :
  Se connecte au serveur FTP, récupère la taille + ouvre un stream via `retrieveFileStream(path)`,
  puis construit et retourne un `File` avec les métadonnées (nom, type MIME, longueur).

- `public boolean uploadFile(Server server, String path, InputStream fileContent)` :
  Upload le flux `fileContent` vers `path` via `ftp.storeFile(path, fileContent)`.
  Ferme aussi le `InputStream` en `finally` (même en cas d’erreur) puis déconnecte le client FTP.

- `public boolean renameFile(Server server, String oldPath, String newPath)` :
  Renomme/déplace un fichier via `ftp.rename(oldPath, newPath)`.

- `public boolean deleteFile(Server server, String path)` :
  Supprime un fichier via `ftp.deleteFile(path)`.

## Helpers

### FtpClientProvider.java :

Ce helper encapsule la création et la fermeture d’un `FTPClient` (Apache Commons Net) afin d’éviter la duplication du code de connexion dans les services.

Il fournit une méthode “happy path” qui :
- se connecte sur `{address, port}`,
- effectue `login(username, password)`,
- force le mode passif (`enterLocalPassiveMode()`),
- force le type binaire (`setFileType(FTP.BINARY_FILE_TYPE)`),
- et retourne le client prêt à l’emploi.

En cas d’échec (connexion ou login), il tente de `disconnect()` puis lève une exception, ce qui permet aux services d’échouer proprement.

Méthodes exposées :
- `public FTPClient connectAndLogin(Server server)` :
  Crée un nouveau client, se connecte et s’authentifie avec le `Server` fourni, configure passif+binaire, puis retourne le client.
  Lève une exception si connect/login échoue.
- `public void disconnectQuietly(FTPClient ftp)` :
  Ferme proprement un client (si connecté) via `logout()` puis `disconnect()`, en ignorant les erreurs (utile en `finally`).

### ResolveResult.java :

Ce helper centralise la logique de “résolution” commune aux controllers `folders/**` et `files/**` :
- récupérer le chemin relatif capturé par le wildcard `/**` via `HandlerMapping`,
- valider la présence du token,
- résoudre l’alias vers un `Server` stocké,
- produire soit une `RequestInfo` (succès), soit une réponse d’erreur prête à retourner (échec).

Il retourne un objet `ResolveResult` contenant :
- `info` : `RequestInfo` (non-null en cas de succès),
- `errorResponse` : `ResponseEntity<String>` (non-null en cas d’erreur).

Règles principales :
- Si `token` est `null` ou blank  → `401 UNAUTHORIZED` avec `{"error":"missing or empty token"}`.
- Si aucun serveur ne correspond à `{token, alias}` → `404 NOT_FOUND` avec `{"error":"server not found"}`.
- Le `folderPath` est calculé depuis le pattern et le path :
  - si le chemin relatif est vide, `folderPath` vaut `"/"`,
  - sinon `folderPath` vaut le chemin relatif extrait.

Méthodes exposées :
- `public static ResolveResult resolveRequest(String alias, HttpServletRequest request, ServerService serverService, String token)` :
  Extrait le chemin demandé, valide le token, récupère le serveur correspondant à l’alias, et retourne soit `RequestInfo`, soit une erreur.

## Data Classes

### RequestInfo.java :

Modèle interne minimal (record) qui transporte les informations déjà résolues par `ResolveResult` afin d’éviter de recalculer/relire plusieurs fois dans les controllers.

Champs :
- `String folderPath` : le chemin relatif (ex: `/`, `mydir`, `mydir/subdir`) utilisé ensuite par `FolderService` / `FileService`.
- `Server server` : le serveur FTP cible (avec ses credentials en clair en mémoire).

Signature :
- `public record RequestInfo(String folderPath, Server server) { }`

### File.java :

Modèle interne utilisé pour représenter un fichier “downloadable” depuis un serveur FTP, avec ses métadonnées nécessaires à la réponse HTTP.

Il contient :
- `InputStream inputStream` : le flux de données 
- `long contentLength` : taille du fichier 
- `String filename` : nom du fichier
- `Optional<String> contentType` : type du fichier deduit.



