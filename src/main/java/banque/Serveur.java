package banque;

import banque.Modeles.*;
import java.nio.charset.StandardCharsets;
import java.rmi.Naming;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.server.UnicastRemoteObject;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Etape 3 du TP RMI : le srv.
 *  on cree l'objet distant
 *  on lance l'annuaire RMI (registry) sur le port 1099
 *  on y depose l'objet sous le nom "banque"
 * A lancer en 1er (clic droit sur ce fichier > Run File).
 */
public class Serveur {

    public static void main(String[] args) {
        try {
            BanqueImpl banque = new BanqueImpl();
            LocateRegistry.createRegistry(1099);
            Naming.rebind("rmi://localhost:1099/banque", banque);
            System.out.println("Serveur E-Banking prêt sur le port 1099.");
        } catch (Exception e) {
            System.out.println("Impossible de démarrer le serveur : " + e.getMessage());
        }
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

    private static final int ESSAIS_MAX = 3;          // 3 mdp faux -> cpt bloque 5 min

    private final BanqueDAO dao;
    private final Random hasard = new Random();
    private final Map<String, Integer> erreurs = new HashMap<>();
    private final Map<String, Long> bloqueJusqua = new HashMap<>();

    public BanqueImpl() throws RemoteException {
        this(new BanqueDAO());
    }

    public BanqueImpl(BanqueDAO dao) throws RemoteException {
        super();
        this.dao = dao;
    }

    // 1. creation de cpt

    @Override
    public synchronized String creerCompte(String nom, String prenom, LocalDate dateNaissance, String telephone,
                                           String email, double salaire, double depotInitial, String motDePasse)
            throws BanqueException {
        if (nom == null || nom.trim().isEmpty() || prenom == null || prenom.trim().isEmpty())
            throw new BanqueException("Le nom et le prénom sont obligatoires.");
        if (dateNaissance == null || !dateNaissance.isBefore(LocalDate.now().minusYears(18)))
            throw new BanqueException("Il faut avoir au moins 18 ans pour ouvrir un compte.");
        if (salaire < 0) throw new BanqueException("Le salaire ne peut pas être négatif.");
        if (depotInitial < 0) throw new BanqueException("Le premier versement ne peut pas être négatif.");
        if (motDePasse == null || motDePasse.length() < 6)
            throw new BanqueException("Le mot de passe doit contenir au moins 6 caractères.");

        try {
            Compte c = new Compte();
            c.numero = nouveauNumero();
            c.nom = nom.trim();
            c.prenom = prenom.trim();
            c.dateNaissance = dateNaissance;
            c.telephone = telephone;
            c.email = email;
            c.salaire = salaire;
            c.solde = depotInitial;
            c.dateOuverture = LocalDate.now();
            dao.creer(c, hacher(motDePasse));
            System.out.println("Nouveau compte : " + c.numero + " (" + c.nomComplet() + ")");
            return c.numero;
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    /** Numero unique de 14 chiffres : on tire au hasard jusqu'a en trouver un libre. */
    private String nouveauNumero() throws SQLException {
        String numero;
        do {
            StringBuilder sb = new StringBuilder();
            sb.append(1 + hasard.nextInt(9));               // pas de 0 au debut
            for (int i = 1; i < 14; i++) sb.append(hasard.nextInt(10));
            numero = sb.toString();
        } while (dao.existe(numero));
        return numero;
    }

    // connexion

    @Override
    public synchronized Compte connexion(String numero, String motDePasse) throws BanqueException {
        numero = nettoyer(numero);
        Long fin = bloqueJusqua.get(numero);
        if (fin != null && fin > System.currentTimeMillis())
            throw new BanqueException("Trop d'erreurs : ce compte est bloqué pendant 5 minutes.");

        try {
            String attendu = dao.motDePasse(numero);
            if (attendu != null && attendu.equals(hacher(motDePasse))) {
                erreurs.remove(numero);
                bloqueJusqua.remove(numero);
                return dao.trouver(numero);
            }
            int nb = erreurs.getOrDefault(numero, 0) + 1;
            if (nb >= ESSAIS_MAX) {
                erreurs.remove(numero);
                bloqueJusqua.put(numero, System.currentTimeMillis() + 5 * 60 * 1000);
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

    // 2. consultation

    @Override
    public synchronized Compte consulterCompte(String numero) throws BanqueException {
        return compte(numero);
    }

    @Override
    public synchronized List<Operation> historique(String numero) throws BanqueException {
        compte(numero);
        try {
            return dao.historique(nettoyer(numero));
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    // 3. versement / retrait

    @Override
    public synchronized double verser(String numero, double montant) throws BanqueException {
        verifierMontant(montant);
        Compte c = compte(numero);
        double solde = c.solde + montant;
        try {
            dao.mouvement(c.numero, montant, solde, "VERSEMENT", "Versement");
        } catch (SQLException e) {
            throw erreurBase(e);
        }
        return solde;
    }

    @Override
    public synchronized double retirer(String numero, double montant) throws BanqueException {
        verifierMontant(montant);
        Compte c = compte(numero);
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
    public synchronized String nomDuTitulaire(String numero) throws BanqueException {
        return compte(numero).nomComplet();
    }

    @Override
    public synchronized double virement(String source, String destination, double montant) throws BanqueException {
        verifierMontant(montant);
        Compte src = compte(source);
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

    // 5. taux de change

    @Override
    public Map<String, Double> tauxDeChange() throws RemoteException {
        try {
            return dao.tauxDeChange();
        } catch (SQLException e) {
            throw new RemoteException("Base de données inaccessible", e);
        }
    }

    // 6. credit

    /** Nb d'ech = (70 - age) x 12 mois, au max 360. 0 si le clt a 70 ans ou plus. */
    @Override
    public synchronized int nombreEcheances(String numero) throws BanqueException {
        int age = compte(numero).getAge();
        if (age >= AGE_MAX_CREDIT) return 0;
        return Math.min((AGE_FIN_CREDIT - age) * 12, ECHEANCES_MAX);
    }

    /** Credit max = 30 % du salaire x nb d'ech. */
    @Override
    public synchronized double creditMaximum(String numero) throws BanqueException {
        Compte c = compte(numero);
        return PART_DU_SALAIRE * c.salaire * nombreEcheances(numero);
    }

    /** Fonction booleenne : vrai si la banque accorde ce mtt. */
    @Override
    public synchronized boolean creditAccorde(String numero, double montant) throws BanqueException {
        return montant > 0 && montant <= creditMaximum(numero);
    }

    @Override
    public synchronized Credit accepterCredit(String numero, double montant) throws BanqueException {
        Compte c = compte(numero);
        if (c.getAge() >= AGE_MAX_CREDIT)
            throw new BanqueException("Crédit refusé : il faut avoir moins de " + AGE_MAX_CREDIT + " ans.");
        if (creditEnCours(numero) != null)
            throw new BanqueException("Vous avez déjà un crédit en cours.");
        if (!creditAccorde(numero, montant))
            throw new BanqueException("Crédit refusé. Le maximum que vous pouvez emprunter est "
                    + Format.argent(creditMaximum(numero)) + ".");

        Credit cr = new Credit();
        cr.montant = montant;
        cr.nbEcheances = nombreEcheances(numero);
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

    /** Montant d'une ech = mtt / nb d'ech (arrondi au centime inferieur). */
    public static double mensualite(double montant, int nbEcheances) {
        return Math.floor(montant / nbEcheances * 100) / 100;
    }

    @Override
    public synchronized Credit creditEnCours(String numero) throws BanqueException {
        compte(numero);
        try {
            return dao.trouverCredit(nettoyer(numero));
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    /** Chaque paiement : une ech en moins et le reste a payer diminue. Renvoie null qd c'est fini. */
    @Override
    public synchronized Credit payerEcheance(String numero) throws BanqueException {
        Compte c = compte(numero);
        Credit cr = creditEnCours(numero);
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
    public synchronized void envoyerMessage(String numero, String auteur, String texte) throws BanqueException {
        compte(numero);
        if (texte == null || texte.trim().isEmpty()) throw new BanqueException("Le message est vide.");
        if (texte.length() > 500) throw new BanqueException("Le message est trop long (500 caractères maximum).");
        String qui = "BANQUE".equals(auteur) ? "BANQUE" : "CLIENT";
        try {
            dao.ajouterMessage(nettoyer(numero), qui, texte.trim());
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    @Override
    public synchronized List<Message> messages(String numero) throws BanqueException {
        compte(numero);
        try {
            return dao.messages(nettoyer(numero));
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    @Override
    public synchronized List<Message> tousLesMessages() throws RemoteException {
        try {
            return dao.messages(null);
        } catch (SQLException e) {
            throw new RemoteException("Base de données inaccessible", e);
        }
    }

    @Override
    public synchronized void bloquerCarte(String numero, boolean bloquee) throws BanqueException {
        Compte c = compte(numero);
        try {
            dao.bloquerCarte(c.numero, bloquee);
            dao.ajouterMessage(c.numero, "BANQUE", bloquee
                    ? "Votre carte a été bloquée. Contactez-nous pour la débloquer."
                    : "Votre carte a été débloquée par votre banquier.");
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    // outils

    private Compte compte(String numero) throws BanqueException {
        try {
            Compte c = dao.trouver(nettoyer(numero));
            if (c == null) throw new BanqueException("Aucun compte ne porte le numéro " + numero + ".");
            return c;
        } catch (SQLException e) {
            throw erreurBase(e);
        }
    }

    private static String nettoyer(String numero) {
        return numero == null ? "" : numero.replaceAll("\\s", "");
    }

    private static void verifierMontant(double montant) throws BanqueException {
        if (Double.isNaN(montant) || montant <= 0) throw new BanqueException("Le montant doit être positif.");
        if (montant > 100_000_000) throw new BanqueException("Montant trop élevé.");
    }

    private static BanqueException erreurBase(SQLException e) {
        System.out.println("Erreur MySQL : " + e.getMessage());
        return new BanqueException("Problème avec la base de données. Vérifiez que WAMP est démarré.");
    }

    /** Empreinte SHA-256 du mdp : on ne stocke jamais le mdp en clair. */
    static String hacher(String motDePasse) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest((motDePasse == null ? "" : motDePasse).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

/**
 * Acces a la base MySQL de WAMP (JDBC).
 * Toutes les reqs utilisent des PreparedStatement (pas d'injection SQL).
 */
class BanqueDAO {

    // WAMP : MySQL sur le port 3306, user root sans mdp
    private static final String URL = "jdbc:mysql://localhost:3306/ebanking?serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = "";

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
