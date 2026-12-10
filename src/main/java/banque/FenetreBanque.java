package banque;

import banque.Modeles.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fenetre principale apres la connexion.
 * En haut : la barre de menu acier. Au centre : une page a la fois (CardLayout).
 */
public class FenetreBanque extends JFrame {

    final BanqueInterface banque;
    final String numero;
    final String jeton;     // donne par le srv a la connexion, envoye a chaque appel
    Compte compte;

    private final CardLayout cartes = new CardLayout();
    private final JPanel centre = new JPanel(cartes);
    private final Map<String, Page> pages = new LinkedHashMap<>();
    private final Map<String, JButton> onglets = new LinkedHashMap<>();
    private final JLabel nomClient = Theme.texte("", 14, Font.BOLD, Color.WHITE);
    private String pageActive;

    /** Chaque page sait se mettre a jour qd on l'affiche. */
    public static abstract class Page extends JPanel {
        protected final FenetreBanque f;

        protected Page(FenetreBanque f) {
            this.f = f;
            setBackground(Theme.BETON);
        }

        public abstract void actualiser();
    }

    public FenetreBanque(BanqueInterface banque, String jeton, Compte compte) {
        super("E-Banking — " + compte.nomComplet());
        this.banque = banque;
        this.jeton = jeton;
        this.numero = compte.numero;
        this.compte = compte;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        // en fermant la fen, le jeton est supprime sur le srv
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                fermerSession();
            }
        });
        Rectangle ecran = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1440, ecran.width), Math.min(900, ecran.height));   // 1440 x 900 si l'ecran est assez grand
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);

        ajouter("Mon coffre", new PageAccueil(this));
        ajouter("Versement et retrait", new PageOperation(this));
        ajouter("Virement", new PageVirement(this));
        ajouter("Historique", new PageHistorique(this));
        ajouter("Crédit", new PageCredit(this));
        ajouter("Devises", new PageDevises(this));
        ajouter("Aide", new PageAide(this));

        JPanel racine = new JPanel(new BorderLayout());
        racine.add(barreDuHaut(), BorderLayout.NORTH);
        racine.add(centre, BorderLayout.CENTER);
        setContentPane(racine);
        afficher("Mon coffre");
    }

    private void ajouter(String nom, Page page) {
        pages.put(nom, page);
        centre.add(page, nom);
    }

    /** Barre acier avc le logo, les onglets et le nom du clt. */
    private JPanel barreDuHaut() {
        JPanel barre = new JPanel(new BorderLayout());
        barre.setBackground(Theme.ACIER);
        barre.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 3, 0, Theme.LAITON), new EmptyBorder(0, 56, 0, 56)));
        barre.setPreferredSize(new Dimension(100, 75));

        JPanel logo = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 26));
        logo.setOpaque(false);
        logo.add(Theme.texte("E", 19, Font.BOLD, new Color(0xF3F1EC)));
        logo.add(Theme.texte("-", 19, Font.BOLD, Theme.LAITON));
        logo.add(Theme.texte("BANKING", 19, Font.BOLD, new Color(0xF3F1EC)));
        barre.add(logo, BorderLayout.WEST);

        JPanel menu = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        menu.setOpaque(false);
        menu.setBorder(new EmptyBorder(0, 40, 0, 0));
        for (String nom : pages.keySet()) {
            JButton b = new JButton(nom);
            b.setFont(Theme.police(Font.PLAIN, 14));
            b.setForeground(Theme.GRIS_CLAIR);
            b.setContentAreaFilled(false);
            b.setFocusPainted(false);
            b.setBorder(new EmptyBorder(24, 13, 21, 13));
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addActionListener(e -> afficher(nom));
            onglets.put(nom, b);
            menu.add(b);
        }
        barre.add(menu, BorderLayout.CENTER);

        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        droite.setOpaque(false);
        JPanel qui = new JPanel(new GridLayout(2, 1));
        qui.setOpaque(false);
        nomClient.setHorizontalAlignment(SwingConstants.RIGHT);
        qui.add(nomClient);
        JLabel num = Theme.texte(Format.numero(numero), 11.5f, Font.PLAIN, Theme.GRIS_CLAIR);
        num.setHorizontalAlignment(SwingConstants.RIGHT);
        qui.add(num);
        droite.add(qui);
        // rond dore avc les initiales : un clic dessus pr se deconnecter
        JLabel initiales = new JLabel("", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.LAITON);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                super.paintComponent(g);
            }
        };
        initiales.setText(compte.prenom.substring(0, 1).toUpperCase() + compte.nom.substring(0, 1).toUpperCase());
        initiales.setFont(Theme.police(Font.BOLD, 14));
        initiales.setForeground(Theme.ACIER);
        initiales.setPreferredSize(new Dimension(40, 40));
        initiales.setToolTipText("Se déconnecter");
        Theme.cliquable(initiales, () -> {
            int ok = JOptionPane.showConfirmDialog(this, "Voulez-vous vous déconnecter ?", "E-Banking",
                    JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) retourConnexion();
        });
        droite.add(initiales);
        JPanel centreVertical = new JPanel(new GridBagLayout());
        centreVertical.setOpaque(false);
        centreVertical.add(droite);
        barre.add(centreVertical, BorderLayout.EAST);
        return barre;
    }

    /** Affiche une page et souligne son onglet en dore. */
    public void afficher(String nom) {
        pageActive = nom;
        for (Map.Entry<String, JButton> e : onglets.entrySet()) {
            boolean actif = e.getKey().equals(nom);
            JButton b = e.getValue();
            b.setForeground(actif ? new Color(0xF3F1EC) : Theme.GRIS_CLAIR);
            b.setFont(Theme.police(actif ? Font.BOLD : Font.PLAIN, 14));
            b.setBorder(actif
                    ? BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 3, 0, Theme.LAITON_CLAIR),
                    new EmptyBorder(24, 13, 18, 13))
                    : new EmptyBorder(24, 13, 21, 13));
        }
        recharger();
        pages.get(nom).actualiser();
        cartes.show(centre, nom);
    }

    /** Ouvre la page Versement et retrait directement en mode "verser" ou "retirer". */
    public void ouvrirOperation(boolean verser) {
        ((PageOperation) pages.get("Versement et retrait")).choisir(verser);
        afficher("Versement et retrait");
    }

    /** Relit le cpt sur le srv (le solde a peut-etre change). */
    public void recharger() {
        try {
            compte = banque.consulterCompte(jeton);
            nomClient.setText(compte.nomComplet());
        } catch (BanqueException e) {
            Theme.erreur(this, e);
            if (e.getMessage().contains("session")) retourConnexion();   // jeton expire : on se reconnecte
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
    }

    private void fermerSession() {
        try {
            banque.deconnexion(jeton);
        } catch (Exception ignore) {
            // le srv est peut-etre deja arrete
        }
    }

    /** Deconnexion : le jeton ne marche plus, on revient a l'ecran de connexion. */
    void retourConnexion() {
        fermerSession();
        dispose();
        new FenetreConnexion(banque).setVisible(true);
    }

    /** Apres une op : on recharge le cpt et on redessine la page affichee. */
    public void apresOperation() {
        recharger();
        pages.get(pageActive).actualiser();
    }
}
