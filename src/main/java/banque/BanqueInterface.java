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
 */
public interface BanqueInterface extends Remote {

    // 1. Ouverture de cpt (le srv renvoie le num unique de 14 chiffres)
    String creerCompte(String nom, String prenom, LocalDate dateNaissance, String telephone,
                       String email, double salaire, double depotInitial, String motDePasse)
            throws RemoteException, BanqueException;

    Compte connexion(String numero, String motDePasse) throws RemoteException, BanqueException;

    // 2. Consultation (solde, releve, infos personnelles)
    Compte consulterCompte(String numero) throws RemoteException, BanqueException;

    List<Operation> historique(String numero) throws RemoteException, BanqueException;

    // 3. Versement / retrait (renvoient le nouveau solde)
    double verser(String numero, double montant) throws RemoteException, BanqueException;

    double retirer(String numero, double montant) throws RemoteException, BanqueException;

    // 4. Virement : on demande d'abord le nom du titulaire, puis on envoie
    String nomDuTitulaire(String numero) throws RemoteException, BanqueException;

    double virement(String source, String destination, double montant)
            throws RemoteException, BanqueException;

    // 5. Taux de change (dinars pr 1 euro, 1 dollar)
    Map<String, Double> tauxDeChange() throws RemoteException;

    // 6. Credit bancaire
    int nombreEcheances(String numero) throws RemoteException, BanqueException;

    double creditMaximum(String numero) throws RemoteException, BanqueException;

    boolean creditAccorde(String numero, double montant) throws RemoteException, BanqueException;

    Credit accepterCredit(String numero, double montant) throws RemoteException, BanqueException;

    Credit creditEnCours(String numero) throws RemoteException, BanqueException;

    Credit payerEcheance(String numero) throws RemoteException, BanqueException;

    // 7. Aide : messagerie avc le banquier et blocage de la carte
    void envoyerMessage(String numero, String auteur, String texte) throws RemoteException, BanqueException;

    List<Message> messages(String numero) throws RemoteException, BanqueException;

    List<Message> tousLesMessages() throws RemoteException;

    void bloquerCarte(String numero, boolean bloquee) throws RemoteException, BanqueException;
}
