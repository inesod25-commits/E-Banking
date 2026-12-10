package banque;

import banque.Modeles.*;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Etape 1 du TP RMI : l'interface de l'objet distant.
 *  elle herite de Remote
 *  toutes ses methodes levent RemoteException
 *
 * Securite : a la connexion le srv donne un jeton (code aleatoire).
 * Ensuite chaque methode recoit ce jeton au lieu du num de cpt :
 * le srv retrouve lui-meme le cpt, un clt ne peut donc agir que sur le sien.
 */
public interface BanqueInterface extends Remote {

    // 1. Ouverture de cpt (le srv renvoie le num unique de 14 chiffres)
    String creerCompte(String nom, String prenom, LocalDate dateNaissance, String telephone,
                       String email, double salaire, double depotInitial, String motDePasse)
            throws RemoteException, BanqueException;

    /** Verifie le mdp et renvoie un jeton de session. */
    String connexion(String numero, String motDePasse) throws RemoteException, BanqueException;

    /** Le jeton ne marche plus apres la deconnexion. */
    void deconnexion(String jeton) throws RemoteException;

    // 2. Consultation (solde, releve, infos personnelles)
    Compte consulterCompte(String jeton) throws RemoteException, BanqueException;

    List<Operation> historique(String jeton) throws RemoteException, BanqueException;

    // 3. Versement / retrait (renvoient le nouveau solde)
    double verser(String jeton, double montant) throws RemoteException, BanqueException;

    double retirer(String jeton, double montant) throws RemoteException, BanqueException;

    // 4. Virement : on demande d'abord le nom du titulaire, puis on envoie
    String nomDuTitulaire(String jeton, String numero) throws RemoteException, BanqueException;

    double virement(String jeton, String destination, double montant)
            throws RemoteException, BanqueException;

    // 5. Taux de change (dinars pr 1 euro, 1 dollar)
    Map<String, Double> tauxDeChange() throws RemoteException;

    // 6. Credit bancaire
    int nombreEcheances(String jeton) throws RemoteException, BanqueException;

    double creditMaximum(String jeton) throws RemoteException, BanqueException;

    boolean creditAccorde(String jeton, double montant) throws RemoteException, BanqueException;

    Credit accepterCredit(String jeton, double montant) throws RemoteException, BanqueException;

    Credit creditEnCours(String jeton) throws RemoteException, BanqueException;

    Credit payerEcheance(String jeton) throws RemoteException, BanqueException;

    // 7. Aide : messagerie avc le banquier et blocage de la carte
    void envoyerMessage(String jeton, String texte) throws RemoteException, BanqueException;

    List<Message> messages(String jeton) throws RemoteException, BanqueException;

    void bloquerCarte(String jeton) throws RemoteException, BanqueException;

    // 8. Espace banquier (bonus) : il se connecte avc son propre mdp
    String connexionBanquier(String identifiant, String motDePasse) throws RemoteException, BanqueException;

    List<Message> tousLesMessages(String jetonBanquier) throws RemoteException, BanqueException;

    Compte compteClient(String jetonBanquier, String numero) throws RemoteException, BanqueException;

    List<Message> messagesClient(String jetonBanquier, String numero) throws RemoteException, BanqueException;

    void repondre(String jetonBanquier, String numero, String texte) throws RemoteException, BanqueException;

    void changerCarte(String jetonBanquier, String numero, boolean bloquee) throws RemoteException, BanqueException;
}
