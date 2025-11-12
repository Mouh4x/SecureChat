# SecureChat (Java, JavaFX, Sockets, AES-GCM + RSA)

Application de messagerie chiffrée pour LAN.

## Prérequis
- JDK 17+ (testé avec Java 21)
- Maven 3.9+

Pour Maven, voici la méthode d'installation qui a bien foctionné pour moi :
Installer Chocolatey depuis  : https://chocolatey.org/install
Puis:

```
choco install maven -y
mvn -v
```
# Après installation
👇
## Build
```
mvn -q -f SecureChat/pom.xml clean package
```

## Lancer le serveur
```
mvn -f SecureChat/pom.xml exec:java -Dexec.mainClass=ensa.safi.securechat.server.SecureChatServer -Dexec.args=5555
```
- Le serveur affiche: `SecureChat Server started on port 5555`.
- Lorsqu’un client s’authentifie et échange la clé: `"[Secure] Chiffrement AES-GCM établi avec le client '<pseudo>'"`.

## Lancer le client (GUI JavaFX)
```
mvn -f SecureChat/pom.xml javafx:run
```
- Renseigner IP/Port/Pseudo puis "Connexion".
- L’interface affiche un cadenas "🔒 AES-GCM" quand la GUI de chat est ouverte.

## Fonctionnement sécurité
- RSA-2048 côté serveur pour publier la clé publique.
- Chaque client génère une clé AES-256, l’envoie chiffrée RSA.
- Messages chiffrés en AES-GCM (IV unique par message, Base64 dans le JSON).
- Le serveur re-chiffre pour chaque destinataire (clé par client).

## Utilisation en LAN (plusieurs PCs)
1. Sur la machine SERVEUR:
   - Lancer le serveur.
   - Trouver l’IPv4 LAN avec `ipconfig` (ex: `192.168.x.y`).
   - Pare-feu Windows: autoriser le serveur en réseau privé ou créer une règle entrante TCP 5555.
2. Sur les machines CLIENTS:
   - Lancer le client.
   - IP: l’adresse LAN du serveur (ex: `192.168.x.y`). Port: `5555`. Pseudo unique.
3. Tous les postes doivent être sur le même réseau privé.

- Le plus simple: zippez le dossier `SecureChat/` et envoyez-le. Côté utilisateurs:
  - Installer Java et Maven
  - Dans le dossier: `mvn -q clean package` puis `mvn javafx:run`
  - Renseigner l’IP du serveur (192.168.x.y) et le port (5555)

## Dépannage
- Si le client n’arrive pas à se connecter:
  - Vérifier que le serveur tourne et écoute (`netstat -ano | findstr :5555`).
  - Vérifier pare-feu (règle entrante TCP 5555 en réseau privé).
  - Vérifier IP et port saisis (pas d’espace caché).
- Si la GUI plante au démarrage avec JavaFX: re-build et vérifiez que Maven télécharge bien JavaFX.

## Évolutions possibles
- Supprimer tout fallback non chiffré côté serveur/client.
- Journalisation des messages chiffrés (fichier JSON, optionnel).
- Signatures/Authentification serveur via certificat.
- Interface: indicateurs d’état (connecté, chiffrement actif).

## Accès via Internet (WAN)

NOTE : Je n'ai pour l'instant pas encore testé cette partie

Pour permettre à des clients extérieurs à votre réseau local de se connecter :

1. Sur la box/routeur de votre FAI (chez le serveur):
   - Configurez une redirection de port (NAT) TCP depuis l’extérieur vers votre machine serveur:
     - Port externe: 5555 → IP locale du serveur (192.168.x.y) Port interne: 5555
   - Optionnel: réservez une IP locale fixe pour le serveur (DHCP reservation).

2. Adresse publique:
   - Trouvez votre IP publique (ex: https://ifconfig.me) ou configurez un DNS dynamique (No-IP, DuckDNS) pour un nom de domaine stable.
   - Les clients se connecteront à cette IP/NDD public, Port 5555.

3. Pare-feu Windows (serveur):
   - Ajoutez une règle entrante TCP 5555 en réseau privé et public, ou autorisez l’appli quand la popup apparaît.

4. Limitations/notes FAI:
   - Si vous êtes derrière un CGNAT (NAT opérateur), la redirection de ports peut être impossible sans option IP publique.
   - Vérifiez auprès de votre FAI, ou utilisez un tunnel (ex: frp, ngrok) comme alternative.

5. Sécurité (recommandations):
   - Changez le port par défaut si nécessaire.
   - Sur WAN, utilisez idéalement TLS (auto-signé ou cert public) pour protéger le handshake RSA contre un MITM, ou pinner la clé publique côté client.
   - Surveillez les logs serveur et limitez le nombre de connexions.
