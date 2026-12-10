package banque;

import banque.Modeles.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.Locale;

/** Premiere fen : connexion (num + mdp) ou ouverture d'un cpt. */
public class FenetreConnexion extends JFrame {

    private final BanqueInterface banque;
    private final CardLayout cartes = new CardLayout();
    private final JPanel droite = new JPanel(cartes);

    // connexion
    private final JTextField numero = Theme.champ();
    private final JPasswordField motDePasse = Theme.champSecret();

    // creation de cpt
    private final JTextField prenom = Theme.champ();
    private final JTextField nom = Theme.champ();
    private final JComboBox<Integer> jour = new JComboBox<>();
    private final JComboBox<String> mois = new JComboBox<>();
    private final JComboBox<Integer> annee = new JComboBox<>();
    private final JTextField telephone = Theme.champ();
    private final JTextField email = Theme.champ();
    private final JTextField salaire = Theme.champ();
    private final JTextField depot = Theme.champ();
    private final JPasswordField mdp1 = Theme.champSecret();
    private final JPasswordField mdp2 = Theme.champSecret();

    public FenetreConnexion(BanqueInterface banque) {
        super("E-Banking — Connexion");
        this.banque = banque;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1200, 760);
        setLocationRelativeTo(null);

        JPanel racine = new JPanel(new GridLayout(1, 2));
        racine.add(new PanneauCoffre());
        droite.setBackground(Theme.BETON);
        droite.add(pageConnexion(), "connexion");
        droite.add(pageCreation(), "creation");
        racine.add(droite);
        setContentPane(racine);
        getRootPane().setDefaultButton(null);
    }

    // connexion

    private JPanel pageConnexion() {
        JPanel col = Theme.colonne();
        col.setBorder(new EmptyBorder(0, 90, 0, 90));
        col.add(Theme.titre("Connexion"));
        col.add(Theme.espace(6));
        col.add(Theme.sousTitre("Entrez votre numéro de compte (14 chiffres) et votre mot de passe."));
        col.add(Theme.espace(28));
        col.add(Theme.avecLibelle("Numéro de compte", numero));
        col.add(Theme.espace(16));
        col.add(Theme.avecLibelle("Mot de passe", motDePasse));
        col.add(Theme.espace(26));

        JButton ouvrir = Theme.bouton("OUVRIR MON COFFRE", Theme.Genre.PLEIN);
        ouvrir.setAlignmentX(LEFT_ALIGNMENT);
        ouvrir.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        ouvrir.addActionListener(e -> seConnecter());
        motDePasse.addActionListener(e -> seConnecter());   // touche Entree
        col.add(ouvrir);
        col.add(Theme.espace(22));

        JPanel bas = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        bas.setOpaque(false);
        bas.setAlignmentX(LEFT_ALIGNMENT);
        bas.add(Theme.texte("Pas encore client ?  ", 14, Font.PLAIN, Theme.GRIS));
        JButton lien = Theme.bouton("Ouvrir un compte", Theme.Genre.LIEN);
        lien.addActionListener(e -> cartes.show(droite, "creation"));
        bas.add(lien);
        col.add(bas);
        return centrer(col);
    }

    private void seConnecter() {
        try {
            String jeton = banque.connexion(numero.getText().trim(), new String(motDePasse.getPassword()));
            motDePasse.setText("");
            Compte c = banque.consulterCompte(jeton);
            new FenetreBanque(banque, jeton, c).setVisible(true);
            dispose();
        } catch (Exception ex) {
            Theme.erreur(this, ex);
        }
    }

    // creation

    private JPanel pageCreation() {
        for (int j = 1; j <= 31; j++) jour.addItem(j);
        for (Month m : Month.values()) mois.addItem(m.getDisplayName(TextStyle.FULL, Locale.FRENCH));
        int an = LocalDate.now().getYear();
        for (int a = an - 18; a >= an - 100; a--) annee.addItem(a);
        annee.setSelectedItem(an - 25);
        for (JComboBox<?> cb : new JComboBox<?>[]{jour, mois, annee}) {
            cb.setFont(Theme.police(Font.PLAIN, 15));
            cb.setBackground(Color.WHITE);
        }

        JPanel col = Theme.colonne();
        col.setBorder(new EmptyBorder(0, 60, 0, 60));
        col.add(Theme.titre("Ouvrir un compte"));
        col.add(Theme.espace(6));
        col.add(Theme.sousTitre("Le serveur vous donnera un numéro de compte unique de 14 chiffres."));
        col.add(Theme.espace(20));

        JPanel grille = new JPanel(new GridLayout(0, 2, 18, 12));
        grille.setOpaque(false);
        grille.setAlignmentX(LEFT_ALIGNMENT);
        grille.add(Theme.avecLibelle("Prénom", prenom));
        grille.add(Theme.avecLibelle("Nom", nom));

        JPanel date = new JPanel(new GridLayout(1, 3, 6, 0));
        date.setOpaque(false);
        date.add(jour);
        date.add(mois);
        date.add(annee);
        grille.add(Theme.avecLibelle("Date de naissance", date));
        grille.add(Theme.avecLibelle("Téléphone", telephone));
        grille.add(Theme.avecLibelle("E-mail", email));
        grille.add(Theme.avecLibelle("Salaire mensuel (DA)", salaire));
        grille.add(Theme.avecLibelle("Premier versement (DA)", depot));
        grille.add(new JLabel());
        grille.add(Theme.avecLibelle("Mot de passe", mdp1));
        grille.add(Theme.avecLibelle("Confirmer le mot de passe", mdp2));
        grille.setMaximumSize(new Dimension(Integer.MAX_VALUE, 420));
        col.add(grille);
        col.add(Theme.espace(8));
        col.add(Theme.texte("6 caractères minimum, avec au moins une majuscule et un caractère spécial (@ # ! ...).",
                12, Font.PLAIN, Theme.GRIS));
        col.add(Theme.espace(24));

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        boutons.setOpaque(false);
        boutons.setAlignmentX(LEFT_ALIGNMENT);
        JButton creer = Theme.bouton("CRÉER MON COMPTE", Theme.Genre.PLEIN);
        creer.addActionListener(e -> creerCompte());
        JButton retour = Theme.bouton("J'AI DÉJÀ UN COMPTE", Theme.Genre.CONTOUR);
        retour.addActionListener(e -> cartes.show(droite, "connexion"));
        boutons.add(creer);
        boutons.add(Box.createHorizontalStrut(12));
        boutons.add(retour);
        col.add(boutons);
        return centrer(col);
    }

    private void creerCompte() {
        try {
            if (!new String(mdp1.getPassword()).equals(new String(mdp2.getPassword())))
                throw new BanqueException("Les deux mots de passe ne sont pas identiques.");
            LocalDate naissance;
            try {
                naissance = LocalDate.of((Integer) annee.getSelectedItem(), mois.getSelectedIndex() + 1,
                        (Integer) jour.getSelectedItem());
            } catch (java.time.DateTimeException d) {
                throw new BanqueException("Cette date de naissance n'existe pas.");
            }
            double sal = Format.lireMontant(salaire.getText());
            double dep = depot.getText().trim().isEmpty() ? 0 : Format.lireMontant(depot.getText());

            String num = banque.creerCompte(nom.getText(), prenom.getText(), naissance, telephone.getText().trim(),
                    email.getText().trim(), sal, dep, new String(mdp1.getPassword()));

            Theme.info(this, "Votre compte est créé !\n\nVotre numéro de compte : " + Format.numero(num)
                    + "\n\nGardez-le bien : il vous servira pour vous connecter.");
            numero.setText(num);
            mdp1.setText("");
            mdp2.setText("");
            cartes.show(droite, "connexion");
        } catch (Exception ex) {
            Theme.erreur(this, ex);
        }
    }

    private static JPanel centrer(JComponent c) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Theme.BETON);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        p.add(c, gc);
        return p;
    }

    /** Panneau de gauche : fond acier, grande porte de coffre et slogan. */
    private static class PanneauCoffre extends JPanel {
        private final Image coffre = new ImageIcon(getClass().getResource("/images/coffre-fonce.png")).getImage();

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Theme.ACIER);
            g.fillRect(0, 0, getWidth(), getHeight());
            ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);   // image lisse
            g.drawImage(coffre, -183, (int) (getHeight() * 0.47) - 239, 478, 478, this);   // la moitie gauche depasse

            // le nom de la banque : E-BANKING avc le tiret dore
            g.setFont(Theme.police(Font.BOLD, 17));
            g.setColor(new Color(0xF3F1EC));
            g.drawString("E", 50, 62);
            int x = 50 + g.getFontMetrics().stringWidth("E");
            g.setColor(Theme.LAITON);
            g.drawString("-", x, 62);
            g.setColor(new Color(0xF3F1EC));
            g.drawString("BANKING", x + g.getFontMetrics().stringWidth("-"), 62);

            g.setFont(Theme.police(Font.BOLD, 35));
            g.drawString("Ouvrez votre coffre.", 50, getHeight() - 106);
            g.setFont(Theme.police(Font.PLAIN, 14));
            g.setColor(Theme.GRIS_CLAIR);
            g.drawString("Votre argent, protégé et disponible à tout moment.", 50, getHeight() - 76);
        }
    }
}
