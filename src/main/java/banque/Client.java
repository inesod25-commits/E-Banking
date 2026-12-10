package banque;

import banque.Modeles.*;
import javax.swing.*;
import java.rmi.Naming;
import java.rmi.registry.LocateRegistry;

/**
 * Etape 4 du TP RMI : le clt.
 *  on cherche l'objet distant ds l'annuaire avc Naming.lookup
 *  on ouvre la fen de connexion
 * Normalement on lance Serveur.java puis Client.java.
 * Si le srv n'est pas encore lance, le clt le demarre lui-meme
 * (pratique pr lancer tout le projet avc le btn Run de NetBeans).
 */
public class Client {

    private static final String ADRESSE = "rmi://localhost:1099/banque";

    public static void main(String[] args) {
        Serveur.filtrerDeserialisation();   // on ne recree que des objets connus (voir Serveur.java)
        BanqueInterface banque;
        try {
            banque = (BanqueInterface) Naming.lookup(ADRESSE);
        } catch (Exception pasDeServeur) {
            try {
                LocateRegistry.createRegistry(1099, null, Serveur.SEULEMENT_CE_PC);
                Naming.rebind(ADRESSE, new BanqueImpl());
                System.out.println("Serveur E-Banking prêt sur le port 1099");
                banque = (BanqueInterface) Naming.lookup(ADRESSE);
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
