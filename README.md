# E-Banking

Banque en ligne en Java RMI, avec une interface graphique Swing (style « coffre-fort ») et une base MySQL sous WAMP.

## Ce qu'il faut

- **WAMP** démarré (icône verte) : MySQL sur le port 3306, utilisateur `root` sans mot de passe.
- **NetBeans** (avec Java 11 ou plus récent).

## 1. Créer la base de données

1. Ouvrez phpMyAdmin : http://localhost/phpmyadmin
2. Cliquez sur l'onglet **Importer**, choisissez le fichier `sql/banque.sql`, puis **Exécuter**.

La base `ebanking` est créée avec 2 comptes de test (mot de passe : `banque123`) :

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
3. (Bonus) Clic droit sur **Banquier.java > Run File** : l'espace du banquier, qui lit les messages des clients, leur répond et débloque les cartes.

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

## Si ça ne marche pas

- « Le serveur ne répond pas » : lancez d'abord `Serveur.java`.
- « Problème avec la base de données » : WAMP n'est pas démarré, ou le fichier `banque.sql` n'a pas été importé.
- Votre MySQL a un mot de passe : changez `PASSWORD` dans `BanqueDAO.java`.
