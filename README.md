# E-Banking

Banque en ligne en Java RMI, avec une interface graphique Swing (style « coffre-fort ») et une base MySQL sous WAMP.

## Ce qu'il faut

- **WAMP** démarré (icône verte) : MySQL sur le port 3306, utilisateur `root` sans mot de passe.
- **NetBeans** (avec Java 11 ou plus récent).

## 1. Créer la base de données

1. Ouvrez phpMyAdmin : http://localhost/phpmyadmin
2. Cliquez sur l'onglet **Importer**, choisissez le fichier `sql/banque.sql`, puis **Exécuter**.

La base `ebanking` est créée avec 2 comptes de test (mot de passe : `Banque@2026!`) :

| Numéro de compte | Client        | Age    |
|------------------|---------------|--------|
| 20261001000001   | Yacine Benali | 30 ans |
| 20261001000002   | Sara Haddad   | 36 ans |

## 2. Ouvrir le projet dans NetBeans

**File > Open Project**, puis choisissez le dossier `E-Banking`. C'est un projet Maven : au premier lancement, NetBeans télécharge le pilote MySQL tout seul (il faut Internet une fois).

## 3. Lancer l'application (dans cet ordre)

Dans `Source Packages > banque` :

Le plus simple : le bouton ▶ vert (Run Project) lance le client, qui démarre aussi le serveur s'il ne tourne pas encore.

Ou bien, étape par étape :

1. Clic droit sur **Serveur.java > Run File**. Attendez le message « Serveur E-Banking prêt sur le port 1099 ».
2. Clic droit sur **Client.java > Run File** : la fenêtre de connexion s'ouvre.
3. (Bonus) Clic droit sur **Banquier.java > Run File** : l'espace du banquier, qui lit les messages des clients, leur répond et débloque les cartes. Identifiant `banquier`, mot de passe `Guichet#2026`.

Vous pouvez lancer plusieurs clients en même temps.

## Les fichiers

| Fichier | Rôle |
|---|---|
| `BanqueInterface.java` | Etape 1 : l'interface distante (hérite de `Remote`) |
| `Serveur.java` | Etapes 2 et 3 : `Serveur` crée l'annuaire RMI (port 1099) ; `BanqueImpl` contient les règles de la banque ; `BanqueDAO` fait les requêtes SQL (JDBC) vers MySQL |
| `Client.java` | Etape 4 : `Naming.lookup` puis ouverture de l'interface |
| `Modeles.java` | Les objets envoyés entre serveur et client (`Compte`, `Operation`, `Credit`, `Message`, `BanqueException`) |
| `FenetreConnexion.java` | Connexion et ouverture de compte |
| `FenetreBanque.java` | La fenêtre principale avec le menu en haut |
| `Pages.java` | Les 7 pages : accueil, versement/retrait, virement, historique, crédit, devises, aide |
| `Theme.java` | Couleurs, police, boutons, champs, affichage des montants (`Format`) |
| `Banquier.java` | Bonus : l'application du banquier |
| `resources/images` | Les deux images de la porte du coffre |
| `resources/polices` | La police Montserrat |

## Les règles du crédit (dans BanqueImpl)

- Il faut avoir **moins de 70 ans**.
- Nombre d'échéances = (70 − âge) × 12 mois, avec un maximum de 360 mois (30 ans).
- Crédit maximum = 30 % du salaire × nombre d'échéances.
- `creditAccorde(numero, montant)` est la fonction booléenne : vrai si le montant ne dépasse pas le maximum.
- Montant d'une échéance = montant ÷ nombre d'échéances, ce qui ne dépasse donc jamais 30 % du salaire.
- A chaque paiement, il reste une échéance de moins et le reste à payer diminue.

## Sécurité

- **Mot de passe** : 6 caractères minimum, avec au moins une majuscule et un caractère spécial. La règle est vérifiée par le serveur (`verifierMotDePasse`).
- **Empreinte avec sel** : le mot de passe n'est jamais enregistré. On stocke `iterations:sel:empreinte`, calculé avec PBKDF2-HMAC-SHA256 (600 000 itérations) et un sel aléatoire différent pour chaque client. Deux clients avec le même mot de passe ont donc deux empreintes différentes.
- **Jeton de session** : à la connexion, le serveur donne un jeton aléatoire de 32 octets. Toutes les actions envoient ce jeton, et le serveur retrouve lui-même le compte : un client ne peut agir que sur le sien. Le jeton expire après 30 minutes sans activité et disparaît à la déconnexion.
- **Banquier** : il a son propre identifiant et mot de passe. Les actions du banquier (lire tous les messages, débloquer une carte) sont refusées aux clients.
- **Contre les attaques par essais** : 3 mauvais mots de passe bloquent le compte 5 minutes ; 10 connexions et 3 créations de compte par minute au maximum depuis un même ordinateur.
- **Chiffrement des communications** : tous les échanges RMI passent par TLS 1.3 (classe `Chiffrement` dans `Serveur.java`). Au premier lancement, le serveur crée son certificat avec `keytool` dans le dossier `.ebanking` de l'utilisateur : `serveur.p12` (clé privée du serveur) et `client.p12` (certificat que le client accepte). Un client sans chiffrement, ou un faux serveur, est refusé.
- **Réseau** : le serveur RMI n'écoute que sur ce PC (`localhost`) et un filtre de désérialisation n'accepte que les classes de Java et du projet.
- **Base de données** : requêtes préparées (pas d'injection SQL), transactions pour les virements. Les accès MySQL peuvent être donnés par les variables `EBANKING_DB_URL`, `EBANKING_DB_USER` et `EBANKING_DB_PASSWORD`.
- **Journal** : le serveur affiche les événements de sécurité (connexions, refus, blocages) sans jamais écrire de mot de passe ni de jeton.

## Si ça ne marche pas

- Message « Chiffrement impossible » : supprimez le dossier `.ebanking` dans votre dossier utilisateur (`C:\Users\<vous>\.ebanking`) puis relancez : le certificat sera recréé.
- « Le serveur ne répond pas » : lancez d'abord `Serveur.java`.
- « Problème avec la base de données » : WAMP n'est pas démarré, ou le fichier `banque.sql` n'a pas été importé.
- Votre MySQL a un mot de passe : définissez les variables d'environnement `EBANKING_DB_USER` et `EBANKING_DB_PASSWORD` avant de lancer le serveur.
