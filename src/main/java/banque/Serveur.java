package banque;

import banque.Modeles.*;
import java.io.InputStream;
import java.io.ObjectInputFilter;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.RMIClientSocketFactory;
import java.rmi.server.RMIServerSocketFactory;
import java.rmi.server.RemoteServer;
import java.rmi.server.ServerNotActiveException;
import java.rmi.server.UnicastRemoteObject;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.sql.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.crypto.SecretKeyFactory;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLServerSocketFactory;
import javax.rmi.ssl.SslRMIClientSocketFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Etape 3 du TP RMI : le srv.
 *  on cree l'objet distant
 *  on lance l'annuaire RMI (registry) sur le port 1099
 *  on y depose l'objet sous le nom "banque"
 * Toutes les communications sont chiffrees (TLS 1.3, voir la classe Chiffrement).
 * A lancer en 1er (clic droit sur ce fichier > Run File).
 */
public class Serveur {

    static final int PORT = 1099;
    static final String NOM = "banque";

    /**
     * Filtre de deserialisation : RMI ne recree que les classes de Java et du projet.
     * Un pirate ne peut pas envoyer un objet piege d'une autre bibliotheque.
     */
    static void filtrerDeserialisation() {
        if (ObjectInputFilter.Config.getSerialFilter() == null)
            ObjectInputFilter.Config.setSerialFilter(ObjectInputFilter.Config.createFilter(
                    "maxdepth=20;maxrefs=10000;maxbytes=1000000;"
                            + "banque.**;java.lang.**;java.util.**;java.time.**;java.math.**;"
                            + "java.rmi.**;javax.rmi.ssl.*;sun.rmi.**;jdk.proxy*;com.sun.proxy.*;!*"));
    }

    /** Cree l'annuaire (chiffre) et y depose l'objet banque. */
    static void demarrer(BanqueImpl banque) throws Exception {
        Registry annuaire = LocateRegistry.createRegistry(PORT, Chiffrement.client(), Chiffrement.serveur());
        annuaire.rebind(NOM, banque);
    }

    /** Cote clt : cherche l'objet banque ds l'annuaire (en passant par TLS). */
    static BanqueInterface trouver() throws Exception {
        Registry annuaire = LocateRegistry.getRegistry("localhost", PORT, Chiffrement.client());
        return (BanqueInterface) annuaire.lookup(NOM);
    }

    public static void main(String[] args) {
        try {
            filtrerDeserialisation();
            Chiffrement.preparer();
            demarrer(new BanqueImpl());
            System.out.println("Serveur E-Banking prêt sur le port 1099 (communications chiffrées TLS 1.3).");
        } catch (Exception e) {
            System.out.println("Impossible de démarrer le serveur : " + e.getMessage());
        }
    }
}

/**
 * Chiffrement des communications entre clt et srv (TLS 1.3).
 * Au 1er lancement on cree, avc l'outil keytool fourni avc Java :
 *  serveur.p12 : la cle privee + le certificat du srv (sert a chiffrer, reste secret)
 *  client.p12  : slt le certificat, pr que le clt reconnaisse le vrai srv
 * Les fichiers sont ranges ds le dossier .ebanking de l'user (pas ds le projet, pas sur GitHub).
 */
class Chiffrement {

    static final Path DOSSIER = Paths.get(System.getProperty("user.home"), ".ebanking");
    static final Path CLES_SERVEUR = DOSSIER.resolve("serveur.p12");
    static final Path CONFIANCE_CLIENT = DOSSIER.resolve("client.p12");
    private static final String MDP = "ebanking-tls";             // protege les fichiers de cles
    private static final String[] PROTOCOLES = {"TLSv1.3"};
    private static RMIServerSocketFactory fabriqueServeur;

    /** Cree les cles si besoin et dit au clt quel certificat accepter. A appeler avant tout echange. */
    static synchronized void preparer() throws Exception {
        if (!Files.exists(CLES_SERVEUR) || !Files.exists(CONFIANCE_CLIENT)) creerCles();
        System.setProperty("javax.net.ssl.trustStore", CONFIANCE_CLIENT.toString());
        System.setProperty("javax.net.ssl.trustStorePassword", MDP);
        System.setProperty("javax.net.ssl.trustStoreType", "PKCS12");
        System.setProperty("javax.rmi.ssl.client.enabledProtocols", "TLSv1.3");
    }

    private static void creerCles() throws Exception {
        Files.createDirectories(DOSSIER);
        Files.deleteIfExists(CLES_SERVEUR);
        Files.deleteIfExists(CONFIANCE_CLIENT);
        Path certificat = DOSSIER.resolve("serveur.crt");
        keytool("-genkeypair", "-alias", "ebanking", "-keyalg", "EC", "-groupname", "secp256r1",
                "-validity", "3650", "-dname", "CN=localhost, O=E-Banking",
                "-ext", "SAN=dns:localhost,ip:127.0.0.1",
                "-storetype", "PKCS12", "-keystore", CLES_SERVEUR.toString(), "-storepass", MDP);
        keytool("-exportcert", "-alias", "ebanking", "-keystore", CLES_SERVEUR.toString(),
                "-storepass", MDP, "-file", certificat.toString());
        keytool("-importcert", "-noprompt", "-alias", "ebanking", "-file", certificat.toString(),
                "-storetype", "PKCS12", "-keystore", CONFIANCE_CLIENT.toString(), "-storepass", MDP);
        Files.deleteIfExists(certificat);
        System.out.println("Certificat du serveur créé dans " + DOSSIER);
    }

    /** Lance keytool (ds le dossier bin de Java). */
    private static void keytool(String... options) throws Exception {
        String exe = System.getProperty("os.name").toLowerCase().contains("win") ? "keytool.exe" : "keytool";
        List<String> commande = new ArrayList<>();
        commande.add(Paths.get(System.getProperty("java.home"), "bin", exe).toString());
        commande.addAll(Arrays.asList(options));
        Process p = new ProcessBuilder(commande).redirectErrorStream(true).start();
        String sortie = new String(p.getInputStream().readAllBytes());
        if (p.waitFor() != 0) throw new IllegalStateException("keytool : " + sortie);
    }

    /** Cote srv : sockets TLS 1.3 qui n'ecoutent que sur ce PC (localhost). */
    static synchronized RMIServerSocketFactory serveur() throws Exception {
        if (fabriqueServeur == null) {
            preparer();
            KeyStore cles = KeyStore.getInstance("PKCS12");
            try (InputStream in = Files.newInputStream(CLES_SERVEUR)) {
                cles.load(in, MDP.toCharArray());
            }
            KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            kmf.init(cles, MDP.toCharArray());
            SSLContext contexte = SSLContext.getInstance("TLS");
            contexte.init(kmf.getKeyManagers(), null, null);
            SSLServerSocketFactory f = contexte.getServerSocketFactory();
            fabriqueServeur = port -> {
                SSLServerSocket s = (SSLServerSocket) f.createServerSocket(port, 50, InetAddress.getLoopbackAddress());
                s.setEnabledProtocols(PROTOCOLES);
                return s;
            };
        }
        return fabriqueServeur;
    }

    /** Cote clt : sockets TLS (le clt n'accepte que le certificat de client.p12). */
    static RMIClientSocketFactory client() {
        return new SslRMIClientSocketFactory();
    }
}

/**
 * Etape 2 du TP RMI : l'implementation de l'objet distant.
 *  elle herite de UnicastRemoteObject
 *  elle implemente l'interface BanqueInterface
 * Toutes les regles de la banque sont ici, cote srv.
 * Les methodes sont "synchronized" : deux clts ne modifient jamais un cpt en meme temps.
 */
class BanqueImpl extends UnicastRemoteObject implements BanqueInterface {

    // Regles du credit donnees par la prof
    public static final int AGE_MAX_CREDIT = 70;     // il faut avoir moins de 70 ans
    public static final int AGE_FIN_CREDIT = 70;     // le credit est rembourse avant 70 ans
    public static final int ECHEANCES_MAX = 360;     // 30 ans max (360 mois)
    public static final double PART_DU_SALAIRE = 0.30; // une ech <= 30 % du salaire

    // Securite
    private static final int ESSAIS_MAX = 3;                       // 3 mdp faux -> cpt bloque 5 min
    private static final long BLOCAGE = 5 * 60 * 1000;             // 5 min
    private static final long DUREE_SESSION = 30 * 60 * 1000;      // jeton valable 30 min sans activite
    private static final int CREATIONS_PAR_MINUTE = 3;             // par ordinateur
    private static final int CONNEXIONS_PAR_MINUTE = 10;           // par ordinateur
    static final int ITERATIONS = 600_000;                         // PBKDF2 : plus c'est grand, plus c'est lent a casser

    private static final SecureRandom ALEA = new SecureRandom();   // vrai hasard pr les jetons, sels et nums

    private final BanqueDAO dao;
    private final Map<String, Integer> erreurs = new HashMap<>();
    private final Map<String, Long> bloqueJusqua = new HashMap<>();
    private final Map<String, Session> sessions = new HashMap<>();
    private final Map<String, long[]> compteurs = new HashMap<>();  // limite de reqs : {debut de la minute, nb}

    /** Une session ouverte : a qui appartient le jeton. */
    private static class Session {
        final String numero;        // num de cpt, ou identifiant du banquier
        final boolean banquier;
        long derniereAction;

        Session(String numero, boolean banquier) {
            this.numero = numero;
            this.banquier = banquier;
            this.derniereAction = System.currentTimeMillis();
        }
    }

    public BanqueImpl() throws RemoteException {
        this(new BanqueDAO());
    }

    public BanqueImpl(BanqueDAO dao) throws RemoteException {
        super(0, Chiffrement.client(), serveurTls());   // echanges chiffres, slt sur ce PC
        this.dao = dao;
    }

    private static RMIServerSocketFactory serveurTls() throws RemoteException {
        try {
            return Chiffrement.serveur();
        } catch (Exception e) {
            throw new RemoteException("Chiffrement impossible : " + e.getMessage());
        }
    }

    // 1. creation de cpt

    @Override
    public synchronized String creerCompte(String nom, String prenom, LocalDate dateNaissance, String telephone,
                                           String email, double salaire, double depotInitial, String motDePasse)
            throws BanqueException {
        nom = verifierNom(nom, "Le nom");
        prenom = verifierNom(prenom, "Le prénom");
        if (dateNaissance == null || !dateNaissance.isBefore(LocalDate.now().minusYears(18)))
            throw new BanqueException("Il faut avoir au moins 18 ans pour ouvrir un compte.");
        if (dateNaissance.isBefore(LocalDate.now().minusYears(120)))
            throw new BanqueException("Date de naissance invalide.");
        telephone = telephone == null ? "" : telephone.trim();
        if (!telephone.matches("[0-9 +]{0,20}"))
            throw new BanqueException("Le téléphone ne doit contenir que des chiffres.");
        email = email == null ? "" : email.trim();
        if (!email.isEmpty() && (email.length() > 80 || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")))
            throw new BanqueException("L'adresse e-mail n'est pas valide.");
        if (!Double.isFinite(salaire) || salaire < 0 || salaire > 100_000_000)
            throw new BanqueException("Le salaire n'est pas valide.");
        if (!Double.isFinite(depotInitial) || depotInitial < 0 || depotInitial > 100_000_000)
            throw new BanqueException("Le premier versement n'est pas valide.");
        verifierMotDePasse(motDePasse);
        limiter("creation:" + machine(), CREATIONS_PAR_MINUTE,
                "Trop de comptes créés depuis cet ordinateur. Réessayez dans une minute.");

        try {
            Compte c = new Compte();
            c.numero = nouveauNumero();
            c.nom = nom;
            c.prenom = prenom;
            c.dateNaissance = dateNaissance;
            c.telephone = telephone;
            c.email = email;
            c.salaire = salaire;
            c.solde = depotInitial;
            c.dateOuverture = LocalDate.now();
            dao.creer(c, hacher(motDePasse));
            journal("nouveau compte " + masquer(c.numero));
            return c.numero;
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    /** Num unique de 14 chiffres : on tire au hasard jusqu'a en trouver un libre. */
    private String nouveauNumero() throws SQLException {
        String numero;
        do {
            StringBuilder sb = new StringBuilder();
            sb.append(1 + ALEA.nextInt(9));               // pas de 0 au debut
            for (int i = 1; i < 14; i++) sb.append(ALEA.nextInt(10));
            numero = sb.toString();
        } while (dao.existe(numero));
        return numero;
    }

    /** Regles du mdp : 6 caracteres min, 1 majuscule, 1 caractere special. */
    static void verifierMotDePasse(String mdp) throws BanqueException {
        if (mdp == null || mdp.length() < 6)
            throw new BanqueException("Le mot de passe doit contenir au moins 6 caractères.");
        if (mdp.length() > 128)
            throw new BanqueException("Le mot de passe est trop long (128 caractères maximum).");
        if (!mdp.matches(".*[A-Z].*"))
            throw new BanqueException("Le mot de passe doit contenir au moins une majuscule.");
        if (!mdp.matches(".*[^A-Za-z0-9].*"))
            throw new BanqueException("Le mot de passe doit contenir au moins un caractère spécial (@, #, !, ?...).");
    }

    // connexion / deconnexion

    @Override
    public synchronized String connexion(String numero, String motDePasse) throws BanqueException {
        limiter("connexion:" + machine(), CONNEXIONS_PAR_MINUTE,
                "Trop de tentatives depuis cet ordinateur. Réessayez dans une minute.");
        numero = nettoyer(numero);
        Long fin = bloqueJusqua.get(numero);
        if (fin != null && fin > System.currentTimeMillis())
            throw new BanqueException("Trop d'erreurs : ce compte est bloqué pendant 5 minutes.");

        try {
            String attendu = dao.motDePasse(numero);
            if (verifier(motDePasse, attendu)) {
                erreurs.remove(numero);
                bloqueJusqua.remove(numero);
                journal("connexion reussie " + masquer(numero));
                return ouvrirSession(numero, false);
            }
            int nb = erreurs.getOrDefault(numero, 0) + 1;
            journal("connexion refusee " + masquer(numero) + " (essai " + nb + ")");
            if (nb >= ESSAIS_MAX) {
                erreurs.remove(numero);
                bloqueJusqua.put(numero, System.currentTimeMillis() + BLOCAGE);
                journal("compte bloque 5 min " + masquer(numero));
                throw new BanqueException("Trop d'erreurs : ce compte est bloqué pendant 5 minutes.");
            }
            erreurs.put(numero, nb);
            // meme msg que le num existe ou non : on ne donne pas d'indice
            throw new BanqueException("Numéro de compte ou mot de passe incorrect. Il vous reste "
                    + (ESSAIS_MAX - nb) + " essai(s).");
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    @Override
    public synchronized void deconnexion(String jeton) {
        if (jeton != null && sessions.remove(jeton) != null) journal("deconnexion");
    }

    /** Nouveau jeton aleatoire (32 octets). L'ancienne session du meme cpt est fermee. */
    private String ouvrirSession(String numero, boolean banquier) {
        sessions.values().removeIf(s -> s.numero.equals(numero) && s.banquier == banquier);
        byte[] octets = new byte[32];
        ALEA.nextBytes(octets);
        String jeton = Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
        sessions.put(jeton, new Session(numero, banquier));
        return jeton;
    }

    /** Retrouve la session du jeton, ou refuse si le jeton est faux ou trop vieux. */
    private Session session(String jeton) throws BanqueException {
        Session s = jeton == null ? null : sessions.get(jeton);
        long maintenant = System.currentTimeMillis();
        if (s != null && maintenant - s.derniereAction > DUREE_SESSION) {
            sessions.remove(jeton);
            s = null;
        }
        if (s == null) {
            journal("acces refuse : jeton invalide ou expire");
            throw new BanqueException("Votre session a expiré. Reconnectez-vous.");
        }
        s.derniereAction = maintenant;
        return s;
    }

    /** Le cpt du clt connecte (jamais celui d'un autre). */
    private Compte monCompte(String jeton) throws BanqueException {
        Session s = session(jeton);
        if (s.banquier) throw new BanqueException("Action réservée aux clients.");
        return compte(s.numero);
    }

    private void verifierBanquier(String jeton) throws BanqueException {
        if (!session(jeton).banquier) {
            journal("acces refuse : action banquier demandee par un client");
            throw new BanqueException("Action réservée au banquier.");
        }
    }

    // 2. consultation

    @Override
    public synchronized Compte consulterCompte(String jeton) throws BanqueException {
        return monCompte(jeton);
    }

    @Override
    public synchronized List<Operation> historique(String jeton) throws BanqueException {
        Compte c = monCompte(jeton);
        try {
            return dao.historique(c.numero);
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    // 3. versement / retrait

    @Override
    public synchronized double verser(String jeton, double montant) throws BanqueException {
        Compte c = monCompte(jeton);
        verifierMontant(montant);
        double solde = c.solde + montant;
        try {
            dao.mouvement(c.numero, montant, solde, "VERSEMENT", "Versement");
        } catch (SQLException e) {
            throw erreurBase(e);
        }
        return solde;
    }

    @Override
    public synchronized double retirer(String jeton, double montant) throws BanqueException {
        Compte c = monCompte(jeton);
        verifierMontant(montant);
        if (c.carteBloquee) throw new BanqueException("Votre carte est bloquée : retrait impossible.");
        if (montant > c.solde)
            throw new BanqueException("Solde insuffisant. Vous avez " + Format.argent(c.solde) + ".");
        double solde = c.solde - montant;
        try {
            dao.mouvement(c.numero, -montant, solde, "RETRAIT", "Retrait");
        } catch (SQLException e) {
            throw erreurBase(e);
        }
        return solde;
    }

    // 4. virement

    @Override
    public synchronized String nomDuTitulaire(String jeton, String numero) throws BanqueException {
        Session s = session(jeton);
        limiter("recherche:" + s.numero, 20, "Trop de recherches. Réessayez dans une minute.");
        return compte(numero).nomComplet();
    }

    @Override
    public synchronized double virement(String jeton, String destination, double montant) throws BanqueException {
        Compte src = monCompte(jeton);
        verifierMontant(montant);
        Compte dst = compte(destination);
        if (src.numero.equals(dst.numero))
            throw new BanqueException("Vous ne pouvez pas faire un virement vers votre propre compte.");
        if (src.carteBloquee) throw new BanqueException("Votre carte est bloquée : virement impossible.");
        if (montant > src.solde)
            throw new BanqueException("Solde insuffisant. Vous avez " + Format.argent(src.solde) + ".");
        try {
            dao.virement(src, dst, montant);
        } catch (SQLException e) {
            throw erreurBase(e);
        }
        return src.solde - montant;
    }

    // 5. taux de change (pas secret : pas besoin de jeton)

    @Override
    public Map<String, Double> tauxDeChange() throws RemoteException {
        try {
            return dao.tauxDeChange();
        } catch (SQLException e) {
            erreurBase(e);
            throw new RemoteException("Base de données inaccessible");
        }
    }

    // 6. credit

    /** Nb d'ech = (70 - age) x 12 mois, au max 360. 0 si le clt a 70 ans ou plus. */
    private static int nombreEcheances(Compte c) {
        int age = c.getAge();
        if (age >= AGE_MAX_CREDIT) return 0;
        return Math.min((AGE_FIN_CREDIT - age) * 12, ECHEANCES_MAX);
    }

    /** Credit max = 30 % du salaire x nb d'ech. */
    private static double creditMaximum(Compte c) {
        return PART_DU_SALAIRE * c.salaire * nombreEcheances(c);
    }

    @Override
    public synchronized int nombreEcheances(String jeton) throws BanqueException {
        return nombreEcheances(monCompte(jeton));
    }

    @Override
    public synchronized double creditMaximum(String jeton) throws BanqueException {
        return creditMaximum(monCompte(jeton));
    }

    /** Fonction booleenne : vrai si la banque accorde ce mtt. */
    @Override
    public synchronized boolean creditAccorde(String jeton, double montant) throws BanqueException {
        return montant > 0 && montant <= creditMaximum(monCompte(jeton));
    }

    @Override
    public synchronized Credit accepterCredit(String jeton, double montant) throws BanqueException {
        Compte c = monCompte(jeton);
        if (c.getAge() >= AGE_MAX_CREDIT)
            throw new BanqueException("Crédit refusé : il faut avoir moins de " + AGE_MAX_CREDIT + " ans.");
        if (creditEnCours(jeton) != null)
            throw new BanqueException("Vous avez déjà un crédit en cours.");
        if (!creditAccorde(jeton, montant))
            throw new BanqueException("Crédit refusé. Le maximum que vous pouvez emprunter est "
                    + Format.argent(creditMaximum(c)) + ".");

        Credit cr = new Credit();
        cr.montant = montant;
        cr.nbEcheances = nombreEcheances(c);
        cr.mensualite = mensualite(montant, cr.nbEcheances);
        cr.echeancesRestantes = cr.nbEcheances;
        cr.resteAPayer = montant;
        cr.dateDebut = LocalDate.now();
        try {
            dao.nouveauCredit(c, cr);
        } catch (SQLException e) {
            throw erreurBase(e);
        }
        return cr;
    }

    /** Mtt d'une ech = mtt / nb d'ech (arrondi au centime inferieur). */
    public static double mensualite(double montant, int nbEcheances) {
        return Math.floor(montant / nbEcheances * 100) / 100;
    }

    @Override
    public synchronized Credit creditEnCours(String jeton) throws BanqueException {
        Compte c = monCompte(jeton);
        try {
            return dao.trouverCredit(c.numero);
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    /** Chaque paiement : une ech en moins et le reste a payer diminue. Renvoie null qd c'est fini. */
    @Override
    public synchronized Credit payerEcheance(String jeton) throws BanqueException {
        Compte c = monCompte(jeton);
        Credit cr = creditEnCours(jeton);
        if (cr == null) throw new BanqueException("Vous n'avez pas de crédit en cours.");
        // la derniere ech paye exactement ce qui reste (a cause des centimes)
        double paye = cr.echeancesRestantes == 1 ? cr.resteAPayer : Math.min(cr.mensualite, cr.resteAPayer);
        if (paye > c.solde)
            throw new BanqueException("Solde insuffisant pour payer l'échéance de " + Format.argent(paye) + ".");
        cr.echeancesRestantes--;
        cr.resteAPayer = Math.round((cr.resteAPayer - paye) * 100) / 100.0;
        if (cr.resteAPayer <= 0) cr.echeancesRestantes = 0;
        try {
            dao.payerEcheance(c, cr, paye);
        } catch (SQLException e) {
            throw erreurBase(e);
        }
        return cr.echeancesRestantes > 0 ? cr : null;
    }

    // 7. aide

    @Override
    public synchronized void envoyerMessage(String jeton, String texte) throws BanqueException {
        Compte c = monCompte(jeton);
        try {
            dao.ajouterMessage(c.numero, "CLIENT", verifierTexte(texte));
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    @Override
    public synchronized List<Message> messages(String jeton) throws BanqueException {
        Compte c = monCompte(jeton);
        try {
            return dao.messages(c.numero);
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    /** Le clt peut slt bloquer SA carte. Seul le banquier peut la debloquer. */
    @Override
    public synchronized void bloquerCarte(String jeton) throws BanqueException {
        Compte c = monCompte(jeton);
        try {
            dao.bloquerCarte(c.numero, true);
            dao.ajouterMessage(c.numero, "BANQUE", "Votre carte a été bloquée. Contactez-nous pour la débloquer.");
            journal("carte bloquee par le client " + masquer(c.numero));
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    // 8. banquier

    @Override
    public synchronized String connexionBanquier(String identifiant, String motDePasse) throws BanqueException {
        limiter("connexion:" + machine(), CONNEXIONS_PAR_MINUTE,
                "Trop de tentatives depuis cet ordinateur. Réessayez dans une minute.");
        String id = identifiant == null ? "" : identifiant.trim();
        String cle = "banquier:" + id;
        Long fin = bloqueJusqua.get(cle);
        if (fin != null && fin > System.currentTimeMillis())
            throw new BanqueException("Trop d'erreurs : connexion bloquée pendant 5 minutes.");
        try {
            if (verifier(motDePasse, dao.motDePasseBanquier(id))) {
                erreurs.remove(cle);
                journal("connexion banquier reussie (" + id + ")");
                return ouvrirSession(id, true);
            }
        } catch (SQLException e) {
            throw erreurBase(e);
        }
        int nb = erreurs.getOrDefault(cle, 0) + 1;
        journal("connexion banquier refusee (essai " + nb + ")");
        if (nb >= ESSAIS_MAX) {
            erreurs.remove(cle);
            bloqueJusqua.put(cle, System.currentTimeMillis() + BLOCAGE);
        } else {
            erreurs.put(cle, nb);
        }
        throw new BanqueException("Identifiant ou mot de passe incorrect.");
    }

    @Override
    public synchronized List<Message> tousLesMessages(String jetonBanquier) throws BanqueException {
        verifierBanquier(jetonBanquier);
        try {
            return dao.messages(null);
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    @Override
    public synchronized Compte compteClient(String jetonBanquier, String numero) throws BanqueException {
        verifierBanquier(jetonBanquier);
        return compte(numero);
    }

    @Override
    public synchronized List<Message> messagesClient(String jetonBanquier, String numero) throws BanqueException {
        verifierBanquier(jetonBanquier);
        try {
            return dao.messages(compte(numero).numero);
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    @Override
    public synchronized void repondre(String jetonBanquier, String numero, String texte) throws BanqueException {
        verifierBanquier(jetonBanquier);
        Compte c = compte(numero);
        try {
            dao.ajouterMessage(c.numero, "BANQUE", verifierTexte(texte));
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    @Override
    public synchronized void changerCarte(String jetonBanquier, String numero, boolean bloquee) throws BanqueException {
        verifierBanquier(jetonBanquier);
        Compte c = compte(numero);
        try {
            dao.bloquerCarte(c.numero, bloquee);
            dao.ajouterMessage(c.numero, "BANQUE", bloquee
                    ? "Votre carte a été bloquée par votre banquier."
                    : "Votre carte a été débloquée par votre banquier.");
            journal("carte " + (bloquee ? "bloquee" : "debloquee") + " par le banquier " + masquer(c.numero));
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    // outils

    private Compte compte(String numero) throws BanqueException {
        try {
            Compte c = dao.trouver(nettoyer(numero));
            if (c == null) throw new BanqueException("Aucun compte ne porte ce numéro.");
            return c;
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    private static String nettoyer(String numero) {
        return numero == null ? "" : numero.replaceAll("\\s", "");
    }

    private static String verifierNom(String s, String quoi) throws BanqueException {
        s = s == null ? "" : s.trim();
        // lettres, espaces, tirets et apostrophes slt (pas de code HTML ds le nom)
        if (!s.matches("[\\p{L}][\\p{L} '\\-]{0,49}"))
            throw new BanqueException(quoi + " ne doit contenir que des lettres (50 maximum).");
        return s;
    }

    private static String verifierTexte(String texte) throws BanqueException {
        if (texte == null || texte.trim().isEmpty()) throw new BanqueException("Le message est vide.");
        if (texte.length() > 500) throw new BanqueException("Le message est trop long (500 caractères maximum).");
        return texte.trim();
    }

    private static void verifierMontant(double montant) throws BanqueException {
        if (!Double.isFinite(montant) || montant <= 0) throw new BanqueException("Le montant doit être positif.");
        if (montant > 100_000_000) throw new BanqueException("Montant trop élevé.");
    }

    /** Limite de reqs : au plus "max" appels par minute pr une meme cle. */
    private void limiter(String cle, int max, String message) throws BanqueException {
        long maintenant = System.currentTimeMillis();
        long[] c = compteurs.get(cle);
        if (c == null || maintenant - c[0] > 60_000) {
            c = new long[]{maintenant, 0};
            compteurs.put(cle, c);
        }
        if (++c[1] > max) {
            journal("limite depassee : " + cle.substring(0, cle.indexOf(':')));
            throw new BanqueException(message);
        }
    }

    /** Adresse de l'ordinateur qui appelle (ou "local" si l'appel ne vient pas du reseau). */
    private static String machine() {
        try {
            return RemoteServer.getClientHost();
        } catch (ServerNotActiveException e) {
            return "local";
        }
    }

    private static BanqueException erreurBase(SQLException e) {
        journal("erreur MySQL : " + e.getMessage());
        return new BanqueException("Problème avec la base de données. Vérifiez que WAMP est démarré.");
    }

    /** Journal de securite : jamais de mdp ni de jeton dedans. */
    static void journal(String evenement) {
        System.out.println("[SECURITE " + LocalDateTime.now().withNano(0) + "] " + evenement);
    }

    /** On ne montre que le debut et la fin du num ds le journal. */
    private static String masquer(String numero) {
        return numero.length() < 8 ? "***" : numero.substring(0, 4) + "******" + numero.substring(numero.length() - 4);
    }

    // mdp : PBKDF2 avc un sel

    /**
     * Empreinte du mdp avc un sel : 16 octets au hasard, differents pr chaque clt.
     * Deux clts avc le meme mdp ont donc deux empreintes differentes.
     * Format stocke ds la BDD : "iterations:sel:empreinte" (sel et empreinte en hexadecimal).
     */
    static String hacher(String motDePasse) {
        byte[] sel = new byte[16];
        ALEA.nextBytes(sel);
        return ITERATIONS + ":" + hex(sel) + ":" + hex(pbkdf2(motDePasse, sel, ITERATIONS));
    }

    /** Recalcule l'empreinte avc le meme sel et compare. */
    static boolean verifier(String motDePasse, String stocke) {
        if (stocke == null) {
            hacher(motDePasse == null ? "" : motDePasse);   // meme temps de calcul que si le cpt existait
            return false;
        }
        String[] p = stocke.split(":");
        if (p.length != 3) return false;
        byte[] attendu = deHex(p[2]);
        byte[] calcule = pbkdf2(motDePasse, deHex(p[1]), Integer.parseInt(p[0]));
        return MessageDigest.isEqual(attendu, calcule);    // comparaison en temps constant
    }

    private static byte[] pbkdf2(String motDePasse, byte[] sel, int iterations) {
        try {
            char[] mdp = (motDePasse == null ? "" : motDePasse).toCharArray();
            PBEKeySpec spec = new PBEKeySpec(mdp, sel, iterations, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hex(byte[] octets) {
        StringBuilder sb = new StringBuilder();
        for (byte b : octets) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static byte[] deHex(String s) {
        byte[] r = new byte[s.length() / 2];
        for (int i = 0; i < r.length; i++) r[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return r;
    }
}

/**
 * Acces a la base MySQL de WAMP (JDBC).
 * Toutes les reqs utilisent des PreparedStatement (pas d'injection SQL).
 */
class BanqueDAO {

    // Les acces a la BDD sont lus ds les variables d'environnement (pas de mdp ecrit ds le code).
    // Sans variable : WAMP par defaut (MySQL sur le port 3306, user root sans mdp).
    private static final String URL = config("EBANKING_DB_URL", "jdbc:mysql://localhost:3306/ebanking?serverTimezone=UTC");
    private static final String USER = config("EBANKING_DB_USER", "root");
    private static final String PASSWORD = config("EBANKING_DB_PASSWORD", "");

    private static String config(String nom, String parDefaut) {
        String v = System.getenv(nom);
        return v == null ? parDefaut : v;
    }

    private Connection connexion() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    // cpts

    public boolean existe(String numero) throws SQLException {
        try (Connection c = connexion();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM compte WHERE numero = ?")) {
            ps.setString(1, numero);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Compte trouver(String numero) throws SQLException {
        try (Connection c = connexion();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM compte WHERE numero = ?")) {
            ps.setString(1, numero);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Compte cpt = new Compte();
                cpt.numero = rs.getString("numero");
                cpt.nom = rs.getString("nom");
                cpt.prenom = rs.getString("prenom");
                cpt.dateNaissance = rs.getDate("date_naissance").toLocalDate();
                cpt.telephone = rs.getString("telephone");
                cpt.email = rs.getString("email");
                cpt.salaire = rs.getDouble("salaire");
                cpt.solde = rs.getDouble("solde");
                cpt.carteBloquee = rs.getBoolean("carte_bloquee");
                cpt.dateOuverture = rs.getDate("date_ouverture").toLocalDate();
                return cpt;
            }
        }
    }

    public String motDePasse(String numero) throws SQLException {
        try (Connection c = connexion();
             PreparedStatement ps = c.prepareStatement("SELECT mot_de_passe FROM compte WHERE numero = ?")) {
            ps.setString(1, numero);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    public String motDePasseBanquier(String identifiant) throws SQLException {
        try (Connection c = connexion();
             PreparedStatement ps = c.prepareStatement("SELECT mot_de_passe FROM banquier WHERE identifiant = ?")) {
            ps.setString(1, identifiant);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /** Cree le cpt et enregistre le depot initial ds l'historique. */
    public void creer(Compte cpt, String empreinteMotDePasse) throws SQLException {
        try (Connection c = connexion()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO compte VALUES (?,?,?,?,?,?,?,?,?,FALSE,?)")) {
                ps.setString(1, cpt.numero);
                ps.setString(2, cpt.nom);
                ps.setString(3, cpt.prenom);
                ps.setDate(4, Date.valueOf(cpt.dateNaissance));
                ps.setString(5, cpt.telephone);
                ps.setString(6, cpt.email);
                ps.setDouble(7, cpt.salaire);
                ps.setDouble(8, cpt.solde);
                ps.setString(9, empreinteMotDePasse);
                ps.setDate(10, Date.valueOf(cpt.dateOuverture));
                ps.executeUpdate();
                if (cpt.solde > 0) {
                    ajouterOperation(c, cpt.numero, "VERSEMENT", "Dépôt à l'ouverture", cpt.solde, cpt.solde);
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void bloquerCarte(String numero, boolean bloquee) throws SQLException {
        try (Connection c = connexion();
             PreparedStatement ps = c.prepareStatement("UPDATE compte SET carte_bloquee = ? WHERE numero = ?")) {
            ps.setBoolean(1, bloquee);
            ps.setString(2, numero);
            ps.executeUpdate();
        }
    }

    // ops

    /** Versement (mtt positif) ou retrait (mtt negatif) : met a jour le solde + historique. */
    public void mouvement(String numero, double variation, double nouveauSolde, String type, String libelle)
            throws SQLException {
        try (Connection c = connexion()) {
            c.setAutoCommit(false);
            try {
                changerSolde(c, numero, nouveauSolde);
                ajouterOperation(c, numero, type, libelle, Math.abs(variation), nouveauSolde);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Virement : les deux cpts changent ds la meme transaction (tout ou rien). */
    public void virement(Compte src, Compte dst, double montant) throws SQLException {
        try (Connection c = connexion()) {
            c.setAutoCommit(false);
            try {
                double soldeSrc = src.solde - montant;
                double soldeDst = dst.solde + montant;
                changerSolde(c, src.numero, soldeSrc);
                changerSolde(c, dst.numero, soldeDst);
                ajouterOperation(c, src.numero, "VIREMENT_EMIS", "Virement à " + dst.nomComplet(), montant, soldeSrc);
                ajouterOperation(c, dst.numero, "VIREMENT_RECU", "Virement de " + src.nomComplet(), montant, soldeDst);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public List<Operation> historique(String numero) throws SQLException {
        List<Operation> liste = new ArrayList<>();
        try (Connection c = connexion();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT * FROM operation WHERE numero = ? ORDER BY date_op DESC, id DESC")) {
            ps.setString(1, numero);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Operation op = new Operation();
                    op.type = rs.getString("type");
                    op.libelle = rs.getString("libelle");
                    op.montant = rs.getDouble("montant");
                    op.soldeApres = rs.getDouble("solde_apres");
                    op.date = rs.getTimestamp("date_op").toLocalDateTime();
                    liste.add(op);
                }
            }
        }
        return liste;
    }

    private void changerSolde(Connection c, String numero, double solde) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE compte SET solde = ? WHERE numero = ?")) {
            ps.setDouble(1, solde);
            ps.setString(2, numero);
            ps.executeUpdate();
        }
    }

    private void ajouterOperation(Connection c, String numero, String type, String libelle,
                                  double montant, double soldeApres) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO operation (numero, type, libelle, montant, solde_apres, date_op) VALUES (?,?,?,?,?,?)")) {
            ps.setString(1, numero);
            ps.setString(2, type);
            ps.setString(3, libelle);
            ps.setDouble(4, montant);
            ps.setDouble(5, soldeApres);
            ps.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
        }
    }

    // taux de change

    public Map<String, Double> tauxDeChange() throws SQLException {
        Map<String, Double> taux = new LinkedHashMap<>();
        try (Connection c = connexion();
             PreparedStatement ps = c.prepareStatement("SELECT devise, taux FROM taux_change ORDER BY devise DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                taux.put(rs.getString(1), rs.getDouble(2));
            }
        }
        return taux;
    }

    // credit

    public Credit trouverCredit(String numero) throws SQLException {
        try (Connection c = connexion();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM credit WHERE numero = ?")) {
            ps.setString(1, numero);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Credit cr = new Credit();
                cr.montant = rs.getDouble("montant");
                cr.nbEcheances = rs.getInt("nb_echeances");
                cr.mensualite = rs.getDouble("mensualite");
                cr.echeancesRestantes = rs.getInt("echeances_restantes");
                cr.resteAPayer = rs.getDouble("reste_a_payer");
                cr.dateDebut = rs.getDate("date_debut").toLocalDate();
                return cr;
            }
        }
    }

    /** Nouveau credit : on l'enregistre et on verse l'argent sur le cpt. */
    public void nouveauCredit(Compte cpt, Credit cr) throws SQLException {
        try (Connection c = connexion()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO credit VALUES (?,?,?,?,?,?,?)")) {
                    ps.setString(1, cpt.numero);
                    ps.setDouble(2, cr.montant);
                    ps.setInt(3, cr.nbEcheances);
                    ps.setDouble(4, cr.mensualite);
                    ps.setInt(5, cr.echeancesRestantes);
                    ps.setDouble(6, cr.resteAPayer);
                    ps.setDate(7, Date.valueOf(cr.dateDebut));
                    ps.executeUpdate();
                }
                double solde = cpt.solde + cr.montant;
                changerSolde(c, cpt.numero, solde);
                ajouterOperation(c, cpt.numero, "CREDIT", "Crédit bancaire accordé", cr.montant, solde);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Paiement d'une ech : le solde baisse, le credit aussi (supprime qd tout est paye). */
    public void payerEcheance(Compte cpt, Credit cr, double paye) throws SQLException {
        try (Connection c = connexion()) {
            c.setAutoCommit(false);
            try {
                if (cr.echeancesRestantes <= 0) {
                    try (PreparedStatement ps = c.prepareStatement("DELETE FROM credit WHERE numero = ?")) {
                        ps.setString(1, cpt.numero);
                        ps.executeUpdate();
                    }
                } else {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE credit SET echeances_restantes = ?, reste_a_payer = ? WHERE numero = ?")) {
                        ps.setInt(1, cr.echeancesRestantes);
                        ps.setDouble(2, cr.resteAPayer);
                        ps.setString(3, cpt.numero);
                        ps.executeUpdate();
                    }
                }
                double solde = cpt.solde - paye;
                changerSolde(c, cpt.numero, solde);
                ajouterOperation(c, cpt.numero, "ECHEANCE", "Echéance du crédit", paye, solde);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    // messagerie

    public void ajouterMessage(String numero, String auteur, String texte) throws SQLException {
        try (Connection c = connexion();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO message (numero, auteur, texte, date_msg) VALUES (?,?,?,?)")) {
            ps.setString(1, numero);
            ps.setString(2, auteur);
            ps.setString(3, texte);
            ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            ps.executeUpdate();
        }
    }

    /** Messages d'un clt (num) ou de tous les clts (num = null). */
    public List<Message> messages(String numero) throws SQLException {
        String sql = numero == null
                ? "SELECT * FROM message ORDER BY date_msg, id"
                : "SELECT * FROM message WHERE numero = ? ORDER BY date_msg, id";
        List<Message> liste = new ArrayList<>();
        try (Connection c = connexion(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (numero != null) ps.setString(1, numero);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Message m = new Message();
                    m.numero = rs.getString("numero");
                    m.auteur = rs.getString("auteur");
                    m.texte = rs.getString("texte");
                    m.date = rs.getTimestamp("date_msg").toLocalDateTime();
                    liste.add(m);
                }
            }
        }
        return liste;
    }
}
