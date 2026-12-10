package banque;

import banque.Modeles.*;
import javax.swing.*;

/**
 * Etape 4 du TP RMI : le clt.
 *  on cherche l'objet distant ds l'annuaire (lookup, voir Serveur.trouver)
 *  on ouvre la fen de connexion
 * Les echanges avc le srv sont chiffres (TLS 1.3).
 * Normalement on lance Serveur.java puis Client.java.
 * Si le srv n'est pas encore lance, le clt le demarre lui-meme
 * (pratique pr lancer tout le projet avc le btn Run de NetBeans).
 */
public class Client {

    public static void main(String[] args) {
        Serveur.filtrerDeserialisation();   // on ne recree que des objets connus (voir Serveur.java)
        BanqueInterface banque;
        try {
            Chiffrement.preparer();         // certificat du srv a accepter
            banque = Serveur.trouver();
        } catch (Exception pasDeServeur) {
            try {
                Serveur.demarrer(new BanqueImpl());
                System.out.println("Serveur E-Banking prêt sur le port 1099 (communications chiffrées TLS 1.3).");
                banque = Serveur.trouver();
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                        "Impossible de démarrer le serveur :\n" + e.getMessage(),
                        "E-Banking", JOptionPane.ERROR_MESSAGE));
                return;
            }
        }
        final BanqueInterface b = banque;
        SwingUtilities.invokeLater(() -> {
            Theme.appliquer();
            new FenetreConnexion(b).setVisible(true);
        });
    }
}
