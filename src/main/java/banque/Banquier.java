package banque;

import banque.Modeles.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Petite application du banquier (bonus) :
 * il lit les msgs des clts, leur repond, et peut bloquer / debloquer une carte.
 * A lancer apres Serveur.java (clic droit > Run File).
 */
public class Banquier extends JFrame {

    private final BanqueInterface banque;
    private final String jeton;     // jeton du banquier, donne par le srv
    private final DefaultListModel<String> clients = new DefaultListModel<>();
    private final JList<String> liste = new JList<>(clients);
    private final JTextArea fil = new JTextArea();
    private final JTextField reponse = Theme.champ();
    private final JLabel etatCarte = Theme.texte(" ", 14, Font.BOLD, Theme.TEXTE);

    public Banquier(BanqueInterface banque, String jeton) {
        super("E-Banking — Espace banquier");
        this.banque = banque;
        this.jeton = jeton;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                try {
                    banque.deconnexion(jeton);
                } catch (Exception ignore) {
                    // srv deja arrete
                }
            }
        });
        setSize(1000, 640);
        setLocationRelativeTo(null);

        JPanel haut = new JPanel(new BorderLayout());
        haut.setBackground(Theme.ACIER);
        haut.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, Theme.LAITON), new EmptyBorder(16, 24, 16, 24)));
        haut.add(Theme.texte("E-BANKING  —  Espace banquier", 18, Font.BOLD, Color.WHITE), BorderLayout.WEST);
        JButton actualiser = Theme.bouton("Actualiser", Theme.Genre.CONTOUR_CLAIR);
        actualiser.setBorder(new EmptyBorder(8, 14, 8, 14));
        actualiser.addActionListener(e -> chargerClients());
        haut.add(actualiser, BorderLayout.EAST);

        liste.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        liste.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) afficherClient(); });
        JScrollPane gauche = new JScrollPane(liste);
        gauche.setPreferredSize(new Dimension(230, 100));
        gauche.setBorder(BorderFactory.createTitledBorder("Clients qui ont écrit"));

        fil.setEditable(false);
        fil.setLineWrap(true);
        fil.setWrapStyleWord(true);
        fil.setFont(Theme.police(Font.PLAIN, 14));
        fil.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel bas = new JPanel(new BorderLayout(10, 10));
        bas.setBorder(new EmptyBorder(10, 0, 0, 0));
        bas.setOpaque(false);
        bas.add(reponse, BorderLayout.CENTER);
        JButton envoyer = Theme.bouton("RÉPONDRE", Theme.Genre.PLEIN);
        envoyer.addActionListener(e -> repondre());
        reponse.addActionListener(e -> repondre());
        bas.add(envoyer, BorderLayout.EAST);
        JPanel cartePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        cartePanel.setOpaque(false);
        cartePanel.add(etatCarte);
        JButton bloquer = Theme.bouton("Bloquer la carte", Theme.Genre.CONTOUR);
        bloquer.addActionListener(e -> changerCarte(true));
        JButton debloquer = Theme.bouton("Débloquer la carte", Theme.Genre.PLEIN);
        debloquer.addActionListener(e -> changerCarte(false));
        cartePanel.add(bloquer);
        cartePanel.add(debloquer);
        bas.add(cartePanel, BorderLayout.SOUTH);

        JPanel centre = new JPanel(new BorderLayout());
        centre.setBackground(Theme.BETON);
        centre.setBorder(new EmptyBorder(14, 14, 14, 14));
        centre.add(new JScrollPane(fil), BorderLayout.CENTER);
        centre.add(bas, BorderLayout.SOUTH);

        JPanel racine = new JPanel(new BorderLayout());
        racine.setBackground(Theme.BETON);
        racine.add(haut, BorderLayout.NORTH);
        racine.add(gauche, BorderLayout.WEST);
        racine.add(centre, BorderLayout.CENTER);
        setContentPane(racine);
        chargerClients();
    }

    private void chargerClients() {
        try {
            String choisi = liste.getSelectedValue();
            Set<String> numeros = new LinkedHashSet<>();
            for (Message m : banque.tousLesMessages(jeton)) if (m.auteur.equals("CLIENT")) numeros.add(m.numero);
            clients.clear();
            for (String n : numeros) clients.addElement(n);
            if (choisi != null) liste.setSelectedValue(choisi, true);
            afficherClient();
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
    }

    private void afficherClient() {
        String n = liste.getSelectedValue();
        if (n == null) {
            fil.setText("Choisissez un client à gauche.");
            etatCarte.setText(" ");
            return;
        }
        try {
            Compte c = banque.compteClient(jeton, n);
            List<Message> msgs = banque.messagesClient(jeton, n);
            StringBuilder sb = new StringBuilder();
            sb.append(c.nomComplet()).append("  —  ").append(Format.numero(n)).append("\n\n");
            for (Message m : msgs) {
                sb.append(m.auteur.equals("CLIENT") ? "CLIENT" : "BANQUE").append("  (")
                        .append(m.date.format(Format.DATE_HEURE)).append(")\n").append(m.texte).append("\n\n");
            }
            fil.setText(sb.toString());
            fil.setCaretPosition(fil.getDocument().getLength());
            etatCarte.setText(c.carteBloquee ? "Carte : BLOQUÉE" : "Carte : active");
            etatCarte.setForeground(c.carteBloquee ? Theme.ROUGE : Theme.VERT);
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
    }

    private void repondre() {
        String n = liste.getSelectedValue();
        if (n == null) return;
        try {
            banque.repondre(jeton, n, reponse.getText());
            reponse.setText("");
            afficherClient();
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
    }

    private void changerCarte(boolean bloquee) {
        String n = liste.getSelectedValue();
        if (n == null) return;
        try {
            banque.changerCarte(jeton, n, bloquee);
            afficherClient();
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
    }

    public static void main(String[] args) {
        Serveur.filtrerDeserialisation();
        SwingUtilities.invokeLater(() -> {
            Theme.appliquer();
            BanqueInterface banque;
            try {
                Chiffrement.preparer();
                banque = Serveur.trouver();   // echanges chiffres (TLS 1.3)
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "Le serveur ne répond pas. Lancez d'abord Serveur.java.");
                return;
            }
            // le banquier se connecte avc son identifiant et son mdp
            JTextField identifiant = Theme.champ();
            JPasswordField mdp = Theme.champSecret();
            JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
            form.add(new JLabel("Identifiant"));
            form.add(identifiant);
            form.add(new JLabel("Mot de passe"));
            form.add(mdp);
            while (true) {
                int ok = JOptionPane.showConfirmDialog(null, form, "Connexion banquier",
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                if (ok != JOptionPane.OK_OPTION) System.exit(0);
                try {
                    String jeton = banque.connexionBanquier(identifiant.getText(), new String(mdp.getPassword()));
                    new Banquier(banque, jeton).setVisible(true);
                    return;
                } catch (Exception e) {
                    mdp.setText("");
                    Theme.erreur(null, e);
                }
            }
        });
    }
}
