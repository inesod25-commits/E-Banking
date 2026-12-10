package banque;

import banque.Modeles.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.rmi.RemoteException;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;

/** Couleurs, polices et composants du style "coffre-fort" (acier, beton, laiton). */
public class Theme {

    public static final Color BETON = new Color(0xE6E4DF);
    public static final Color BETON_CLAIR = new Color(0xF4F3EF);
    public static final Color ACIER = new Color(0x2B323B);
    public static final Color ACIER_2 = new Color(0x343C46);
    public static final Color ACIER_3 = new Color(0x4A5462);
    public static final Color LAITON = new Color(0xA9824B);
    public static final Color LAITON_CLAIR = new Color(0xE3C48F);
    public static final Color TEXTE = new Color(0x22272E);
    public static final Color GRIS = new Color(0x6B6F76);
    public static final Color GRIS_CLAIR = new Color(0x9AA3AF);
    public static final Color LIGNE = new Color(0xD3CFC6);
    public static final Color VERT = new Color(0x3F8A63);
    public static final Color VERT_CLAIR = new Color(0x8FD1AE);
    public static final Color ROUGE = new Color(0xB0553F);
    public static final Color ROUGE_CLAIR = new Color(0xF0A497);

    private static Font normale, grasse;

    /** Police Montserrat, rangee ds src/main/resources/polices (normale et grasse). */
    public static Font police(int style, float taille) {
        if (normale == null) {
            normale = charger("/polices/Montserrat-Regular.ttf");
            grasse = charger("/polices/Montserrat-Bold.ttf");
            // on les declare aussi a Java pr les textes en HTML (<html>...)
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(normale);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(grasse);
        }
        return (style == Font.BOLD ? grasse : normale).deriveFont(taille);
    }

    /** Meme police avc des lettres plus espacees (pr les petites lignes en majuscules). */
    public static Font espacee(Font f) {
        java.util.Map<java.awt.font.TextAttribute, Object> a = new java.util.HashMap<>();
        a.put(java.awt.font.TextAttribute.TRACKING, 0.25);
        return f.deriveFont(a);
    }

    private static Font charger(String fichier) {
        try {
            return Font.createFont(Font.TRUETYPE_FONT, Theme.class.getResourceAsStream(fichier));
        } catch (Exception e) {
            return new Font("SansSerif", Font.PLAIN, 12);   // si le fichier manque
        }
    }

    // textes

    public static JLabel texte(String t, float taille, int style, Color couleur) {
        JLabel l = new JLabel(t);
        l.setFont(police(style, taille));
        l.setForeground(couleur);
        return l;
    }

    public static JLabel titre(String t) {
        return texte(t, 28, Font.BOLD, TEXTE);
    }

    public static JLabel sousTitre(String t) {
        return texte(t, 14, Font.PLAIN, GRIS);
    }

    /** Petit titre dore en majuscules au-dessus d'un bloc. */
    public static JLabel etiquette(String t) {
        return texte(t, 12, Font.BOLD, LAITON);
    }

    // btns

    public enum Genre { PLEIN, CONTOUR, CONTOUR_CLAIR, DANGER, LIEN }

    /** Bouton plat dessine a la main (meme rendu sur Windows, Mac et Linux). */
    public static JButton bouton(String texte, Genre genre) {
        JButton b = new JButton(texte) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean survol = getModel().isRollover() && isEnabled();
                int w = getWidth(), h = getHeight();
                switch (genre) {
                    case PLEIN:
                        g2.setColor(survol ? LAITON.darker() : LAITON);
                        g2.fillRect(0, 0, w, h);
                        break;
                    case DANGER:
                        g2.setColor(survol ? ROUGE.darker() : ROUGE);
                        g2.fillRect(0, 0, w, h);
                        break;
                    case CONTOUR:
                        g2.setColor(survol ? new Color(0xDCD8CF) : new Color(0, 0, 0, 0));
                        g2.fillRect(0, 0, w, h);
                        g2.setColor(ACIER);
                        g2.setStroke(new BasicStroke(1.5f));
                        g2.drawRect(1, 1, w - 2, h - 2);
                        break;
                    case CONTOUR_CLAIR:
                        g2.setColor(survol ? ACIER_2 : new Color(0, 0, 0, 0));
                        g2.fillRect(0, 0, w, h);
                        g2.setColor(ACIER_3.brighter());
                        g2.setStroke(new BasicStroke(1.5f));
                        g2.drawRect(1, 1, w - 2, h - 2);
                        break;
                    case LIEN:
                        break;
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFont(police(Font.BOLD, genre == Genre.LIEN ? 13 : 13.5f));
        if (genre == Genre.PLEIN) b.setForeground(new Color(0x1C2026));
        else if (genre == Genre.DANGER || genre == Genre.CONTOUR_CLAIR) b.setForeground(Color.WHITE);
        else if (genre == Genre.LIEN) b.setForeground(LAITON);
        else b.setForeground(ACIER);
        b.setBorder(genre == Genre.LIEN ? new EmptyBorder(2, 0, 2, 0) : new EmptyBorder(13, 24, 13, 24));
        return b;
    }

    // champs

    public static Border bordureChamp(Color couleur) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(couleur, 2), new EmptyBorder(9, 12, 9, 12));
    }

    private static void styler(JTextField c, float taille) {
        c.setFont(police(Font.PLAIN, taille));
        c.setForeground(TEXTE);
        c.setBackground(Color.WHITE);
        c.setCaretColor(TEXTE);
        c.setBorder(bordureChamp(new Color(0xCFCAC0)));
        // la bordure devient doree qd on ecrit ds le champ
        c.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent e) { c.setBorder(bordureChamp(LAITON)); }
            public void focusLost(java.awt.event.FocusEvent e) { c.setBorder(bordureChamp(new Color(0xCFCAC0))); }
        });
    }

    public static JTextField champ() {
        JTextField c = new JTextField(18);
        styler(c, 15);
        return c;
    }

    public static JPasswordField champSecret() {
        JPasswordField c = new JPasswordField(18);
        styler(c, 15);
        return c;
    }

    /** Grand champ pr taper un mtt. */
    public static JTextField champMontant() {
        JTextField c = new JTextField(10);
        styler(c, 34);
        c.setFont(police(Font.BOLD, 34));
        return c;
    }

    /** Un libelle au-dessus d'un champ. */
    public static JPanel avecLibelle(String libelle, JComponent champ) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(texte(libelle, 12.5f, Font.PLAIN, GRIS), BorderLayout.NORTH);
        p.add(champ, BorderLayout.CENTER);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    // blocs

    /** Bloc clair avc une fine bordure. */
    public static JPanel bloc() {
        JPanel p = new JPanel();
        p.setBackground(BETON_CLAIR);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LIGNE), new EmptyBorder(22, 26, 22, 26)));
        return p;
    }

    /** Bloc fonce couleur acier, de largeur fixe (la hauteur s'adapte au contenu). */
    public static JPanel blocSombre(int largeur) {
        JPanel p = new JPanel() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(largeur, super.getPreferredSize().height);
            }
        };
        p.setBackground(ACIER);
        p.setBorder(new EmptyBorder(24, 26, 24, 26));
        return p;
    }

    /** Colonne verticale transparente (les elements sont alignes a gauche). */
    public static JPanel colonne() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    public static Component espace(int h) {
        return Box.createVerticalStrut(h);
    }

    /** Ligne "intitule ............ valeur" utilisee ds les recapitulatifs. */
    public static JPanel ligne(String gauche, String droite, boolean sombre) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, sombre ? new Color(0x3B444F) : LIGNE),
                new EmptyBorder(9, 0, 9, 0)));
        p.add(texte(gauche, 14, Font.PLAIN, sombre ? GRIS_CLAIR : GRIS), BorderLayout.WEST);
        JLabel d = texte(droite, 14, Font.BOLD, sombre ? Color.WHITE : TEXTE);
        p.add(d, BorderLayout.EAST);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        return p;
    }

    /** Une ligne de l'historique : point vert/rouge, libelle + date, mtt. */
    public static JPanel ligneOperation(Operation op) {
        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, LIGNE), new EmptyBorder(10, 0, 10, 0)));
        boolean sortie = op.estUneSortie();
        Color couleurPoint = sortie ? new Color(0xC9705F) : new Color(0x5BA37E);
        JLabel point = new JLabel() {          // petit rond de couleur : vert = entree, rouge = sortie
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(couleurPoint);
                g2.fillOval(0, getHeight() / 2 - 4, 8, 8);
            }
        };
        point.setPreferredSize(new Dimension(22, 8));
        p.add(point, BorderLayout.WEST);
        JPanel milieu = colonne();
        milieu.add(texte(op.libelle, 14.5f, Font.PLAIN, TEXTE));
        milieu.add(texte(op.date.format(Format.DATE_HEURE), 12, Font.PLAIN, GRIS));
        p.add(milieu, BorderLayout.CENTER);
        p.add(texte((sortie ? "−" : "+") + Format.argent(op.montant), 14.5f, Font.BOLD, sortie ? ROUGE : VERT),
                BorderLayout.EAST);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        return p;
    }

    /** Rend un label cliquable (ex : "Tout voir"). */
    public static void cliquable(JLabel l, Runnable action) {
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        l.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { action.run(); }
        });
    }

    // msgs

    public static void erreur(Component parent, Exception e) {
        String msg;
        if (e instanceof BanqueException) msg = e.getMessage();
        else if (e instanceof NumberFormatException) msg = "Tapez un montant valide (exemple : 20000).";
        else if (e instanceof RemoteException) msg = "Le serveur ne répond pas. Lancez d'abord Serveur.java.";
        else msg = "Erreur : " + e.getMessage();
        JOptionPane.showMessageDialog(parent, msg, "E-Banking", JOptionPane.WARNING_MESSAGE);
    }

    public static void info(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "E-Banking", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Reglages generaux de Swing a appeler au demarrage. */
    public static void appliquer() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        UIManager.put("OptionPane.messageFont", police(Font.PLAIN, 14));
        UIManager.put("OptionPane.buttonFont", police(Font.BOLD, 13));
        UIManager.put("Label.font", police(Font.PLAIN, 14));
        UIManager.put("ComboBox.font", police(Font.PLAIN, 14));
        UIManager.put("Table.font", police(Font.PLAIN, 14));
        UIManager.put("TableHeader.font", police(Font.BOLD, 12));
        UIManager.put("TextArea.font", police(Font.PLAIN, 14));
    }
}

/** Petites fonctions pr afficher les mtts et les dates en francais. */
class Format {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    public static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm");

    /** 250000.0 -> "250 000,00 DA" */
    public static String argent(double montant) {
        return nombre(montant) + " DA";
    }

    /** 250000.0 -> "250 000,00" */
    public static String nombre(double montant) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.FRANCE);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        // Java met des espaces speciales : on les remplace par des espaces normales
        return nf.format(montant).replace(' ', ' ').replace(' ', ' ');
    }

    /** "20261001000001" -> "2026 1001 0000 01" (plus facile a lire) */
    public static String numero(String n) {
        if (n == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n.length(); i++) {
            if (i > 0 && i % 4 == 0) sb.append(' ');
            sb.append(n.charAt(i));
        }
        return sb.toString();
    }

    /** Lit un mtt tape par l'user : "20 000,50" ou "20000.5" -> 20000.5 */
    public static double lireMontant(String texte) throws NumberFormatException {
        String t = texte.replace(" ", "").replace(' ', ' ').replace(" ", "")
                .replace("DA", "").replace(',', '.');
        return Double.parseDouble(t);
    }
}
