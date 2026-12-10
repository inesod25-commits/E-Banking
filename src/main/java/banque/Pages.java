package banque;

import banque.Modeles.*;
import java.awt.*;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Accueil "Mon coffre" : slt le solde et l'historique.
 * A droite, une image de la porte du coffre (fichier images/coffre-clair.png).
 */
class PageAccueil extends FenetreBanque.Page {

    private final JLabel solde = Theme.texte("", 98, Font.BOLD, Theme.TEXTE);          // 250 000
    private final JLabel centimes = Theme.texte("", 32, Font.BOLD, Theme.LAITON);       // ,00 DA
    private final JLabel infos = Theme.texte("", 13, Font.PLAIN, Theme.GRIS);
    private final JLabel ceMois = Theme.texte("", 13, Font.BOLD, Theme.VERT);
    private final JPanel listeHisto = Theme.colonne();

    /** L'image de la porte du coffre, rangee ds src/main/resources/images. */
    private final Image coffre = new ImageIcon(getClass().getResource("/images/coffre-clair.png")).getImage();

    public PageAccueil(FenetreBanque f) {
        super(f);
        setLayout(new BorderLayout());

        JPanel gauche = Theme.colonne();
        gauche.setBorder(new EmptyBorder(50, 56, 30, 0));
        gauche.setPreferredSize(new Dimension(700, 100));

        gauche.add(Theme.texte("Solde disponible dans votre coffre", 15, Font.PLAIN, Theme.GRIS));
        FlowLayout enLigne = new FlowLayout(FlowLayout.LEFT, 0, 0);
        enLigne.setAlignOnBaseline(true);                    // les deux textes poses sur la meme ligne
        JPanel ligneSolde = new JPanel(enLigne);
        ligneSolde.setOpaque(false);
        ligneSolde.setAlignmentX(LEFT_ALIGNMENT);
        ligneSolde.add(solde);
        ligneSolde.add(centimes);
        ligneSolde.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        gauche.add(ligneSolde);
        gauche.add(Theme.espace(6));

        // une seule ligne : num . nom . entrees du mois
        infos.setFont(Theme.espacee(infos.getFont()));
        JPanel ligneInfos = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        ligneInfos.setOpaque(false);
        ligneInfos.setAlignmentX(LEFT_ALIGNMENT);
        ligneInfos.add(infos);
        ligneInfos.add(ceMois);
        ligneInfos.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        gauche.add(ligneInfos);
        gauche.add(Theme.espace(30));

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        boutons.setOpaque(false);
        boutons.setAlignmentX(LEFT_ALIGNMENT);
        JButton verser = Theme.bouton("VERSER", Theme.Genre.PLEIN);
        verser.addActionListener(e -> f.ouvrirOperation(true));
        JButton retirer = Theme.bouton("RETIRER", Theme.Genre.CONTOUR);
        retirer.addActionListener(e -> f.ouvrirOperation(false));
        JButton virement = Theme.bouton("VIREMENT", Theme.Genre.CONTOUR);
        virement.addActionListener(e -> f.afficher("Virement"));
        boutons.add(verser);
        boutons.add(Box.createHorizontalStrut(12));
        boutons.add(retirer);
        boutons.add(Box.createHorizontalStrut(12));
        boutons.add(virement);
        for (JButton b : new JButton[]{verser, retirer, virement}) b.setBorder(new EmptyBorder(16, 30, 16, 30));
        boutons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        gauche.add(boutons);
        gauche.add(Theme.espace(40));

        // titre "Historique ......... Tout voir" avc un trait acier au-dessus
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(2, 0, 0, 0, Theme.ACIER), new EmptyBorder(14, 0, 4, 0)));
        entete.add(Theme.etiquette("Historique"), BorderLayout.WEST);
        JLabel toutVoir = Theme.texte("Tout voir", 13, Font.PLAIN, Theme.GRIS);
        Theme.cliquable(toutVoir, () -> f.afficher("Historique"));
        entete.add(toutVoir, BorderLayout.EAST);
        entete.setAlignmentX(LEFT_ALIGNMENT);
        entete.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        gauche.add(entete);
        listeHisto.setAlignmentX(LEFT_ALIGNMENT);
        gauche.add(listeHisto);

        add(gauche, BorderLayout.WEST);
    }

    @Override
    public void actualiser() {
        Compte c = f.compte;
        infos.setText(Format.numero(c.numero) + "  ·  " + c.nomComplet().toUpperCase() + "  ·  ");
        listeHisto.removeAll();
        try {
            List<Operation> ops = f.banque.historique(f.numero);
            double entrees = 0;
            for (Operation op : ops) {
                if (YearMonth.from(op.date).equals(YearMonth.now()) && !op.estUneSortie()) entrees += op.montant;
            }
            ceMois.setText(entrees > 0 ? "▲ +" + Format.argent(entrees) + " ce mois" : "");
            for (int i = 0; i < Math.min(5, ops.size()); i++) listeHisto.add(Theme.ligneOperation(ops.get(i)));
            if (ops.isEmpty()) listeHisto.add(Theme.texte("Aucune opération pour le moment.", 14, Font.PLAIN, Theme.GRIS));
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
        if (c.carteBloquee) {
            ceMois.setForeground(Theme.ROUGE);
            ceMois.setText("Carte bloquée — voir la page Aide");
        } else {
            ceMois.setForeground(Theme.VERT);
        }

        afficherSolde(c.solde);
        revalidate();
        repaint();
    }

    private void afficherSolde(double montant) {
        String s = Format.nombre(montant);
        int virgule = s.lastIndexOf(',');
        solde.setText(s.substring(0, virgule));
        centimes.setText(s.substring(virgule) + " DA");
    }

    /** La grande porte du coffre, coupee par le bord droit de la fen. */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int taille = getHeight() * 139 / 100;        // l'image suit la hauteur de la fen
        int x = getWidth() - taille * 63 / 100;      // une partie du coffre depasse a droite
        int y = (getHeight() - taille) / 2;          // centre en hauteur
        ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);   // image lisse
        g.drawImage(coffre, x, y, taille, taille, this);
    }
}

/** Versement et retrait : on choisit l'op, on tape le mtt, on valide. */
class PageOperation extends FenetreBanque.Page {

    private boolean verser = true;
    private final JPanel choix = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    private final JLabel libelleMontant = Theme.texte("Montant à verser (DA)", 12.5f, Font.PLAIN, Theme.GRIS);
    private final JTextField montant = Theme.champMontant();
    private final JLabel apres = Theme.texte(" ", 15, Font.PLAIN, Theme.TEXTE);
    private final JButton valider = Theme.bouton("VALIDER LE VERSEMENT", Theme.Genre.PLEIN);
    private final JLabel soldeActuel = Theme.texte("", 32, Font.BOLD, Color.WHITE);
    private final JPanel derniers = Theme.colonne();

    public PageOperation(FenetreBanque f) {
        super(f);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(36, 56, 36, 56));

        JPanel haut = Theme.colonne();
        haut.add(Theme.titre("Versement et retrait"));
        haut.add(Theme.espace(4));
        haut.add(Theme.sousTitre("Ajoutez ou retirez de l'argent de votre coffre."));
        haut.add(Theme.espace(24));
        add(haut, BorderLayout.NORTH);

        // bloc de gauche : le formulaire
        JPanel bloc = Theme.bloc();
        bloc.setLayout(new BoxLayout(bloc, BoxLayout.Y_AXIS));
        choix.setOpaque(false);
        choix.setAlignmentX(LEFT_ALIGNMENT);
        bloc.add(choix);
        bloc.add(Theme.espace(26));
        bloc.add(libelleMontant);
        bloc.add(Theme.espace(6));
        montant.setAlignmentX(LEFT_ALIGNMENT);
        montant.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        montant.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { apercu(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { apercu(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { apercu(); }
        });
        montant.addActionListener(e -> valider());
        bloc.add(montant);
        bloc.add(Theme.espace(14));

        JPanel rapides = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        rapides.setOpaque(false);
        rapides.setAlignmentX(LEFT_ALIGNMENT);
        for (int m : new int[]{5000, 10000, 20000, 50000}) {
            JButton b = Theme.bouton(Format.nombre(m).replace(",00", ""), Theme.Genre.CONTOUR);
            b.setBorder(new EmptyBorder(8, 14, 8, 14));
            b.addActionListener(e -> montant.setText(String.valueOf(m)));
            rapides.add(b);
            rapides.add(Box.createHorizontalStrut(8));
        }
        bloc.add(rapides);
        bloc.add(Theme.espace(22));
        apres.setAlignmentX(LEFT_ALIGNMENT);
        bloc.add(apres);
        bloc.add(Theme.espace(22));
        valider.setAlignmentX(LEFT_ALIGNMENT);
        valider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        valider.addActionListener(e -> valider());
        bloc.add(valider);

        // bloc de droite (acier) : solde actuel + derniers mouvements
        JPanel droite = Theme.blocSombre(400);
        droite.setLayout(new BoxLayout(droite, BoxLayout.Y_AXIS));
        droite.add(Theme.texte("Solde actuel", 13, Font.PLAIN, Theme.GRIS_CLAIR));
        droite.add(Theme.espace(4));
        droite.add(soldeActuel);
        droite.add(Theme.espace(26));
        droite.add(Theme.etiquette("Derniers versements et retraits"));
        droite.add(Theme.espace(8));
        derniers.setAlignmentX(LEFT_ALIGNMENT);
        droite.add(derniers);

        JPanel centre = new JPanel(new BorderLayout(28, 0));
        centre.setOpaque(false);
        JPanel haut2 = new JPanel(new BorderLayout());
        haut2.setOpaque(false);
        haut2.add(bloc, BorderLayout.NORTH);
        centre.add(haut2, BorderLayout.CENTER);
        JPanel haut3 = new JPanel(new BorderLayout());
        haut3.setOpaque(false);
        haut3.add(droite, BorderLayout.NORTH);
        centre.add(haut3, BorderLayout.EAST);
        add(centre, BorderLayout.CENTER);
        choisir(true);
    }

    /** true = verser, false = retirer */
    public void choisir(boolean verser) {
        this.verser = verser;
        // le btn choisi est dore, l'autre a juste un contour
        JButton v = Theme.bouton("↓  VERSER", verser ? Theme.Genre.PLEIN : Theme.Genre.CONTOUR);
        JButton r = Theme.bouton("↑  RETIRER", verser ? Theme.Genre.CONTOUR : Theme.Genre.PLEIN);
        v.addActionListener(e -> choisir(true));
        r.addActionListener(e -> choisir(false));
        choix.removeAll();
        choix.add(v);
        choix.add(r);
        choix.revalidate();
        choix.repaint();
        libelleMontant.setText(verser ? "Montant à verser (DA)" : "Montant à retirer (DA)");
        valider.setText(verser ? "VALIDER LE VERSEMENT" : "VALIDER LE RETRAIT");
        montant.setText("");
        apercu();
    }

    private void apercu() {
        try {
            double m = Format.lireMontant(montant.getText());
            double nouveau = verser ? f.compte.solde + m : f.compte.solde - m;
            apres.setForeground(nouveau < 0 ? Theme.ROUGE : Theme.TEXTE);
            apres.setText(nouveau < 0 ? "Solde insuffisant."
                    : "Nouveau solde après l'opération :  " + Format.argent(nouveau));
        } catch (Exception e) {
            apres.setForeground(Theme.GRIS);
            apres.setText("Tapez un montant ou choisissez un montant rapide.");
        }
    }

    private void valider() {
        try {
            double m = Format.lireMontant(montant.getText());
            double nouveau = verser ? f.banque.verser(f.numero, m) : f.banque.retirer(f.numero, m);
            Theme.info(this, (verser ? "Versement" : "Retrait") + " de " + Format.argent(m)
                    + " effectué.\nNouveau solde : " + Format.argent(nouveau));
            montant.setText("");
            f.apresOperation();
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
    }

    @Override
    public void actualiser() {
        soldeActuel.setText(Format.argent(f.compte.solde));
        derniers.removeAll();
        try {
            List<Operation> ops = f.banque.historique(f.numero);
            int n = 0;
            for (Operation op : ops) {
                if (!op.type.equals("VERSEMENT") && !op.type.equals("RETRAIT")) continue;
                boolean sortie = op.estUneSortie();
                JPanel l = new JPanel(new BorderLayout());
                l.setOpaque(false);
                l.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0x3B444F)), new EmptyBorder(10, 0, 10, 0)));
                JPanel g = Theme.colonne();
                g.add(Theme.texte(op.libelle, 14, Font.PLAIN, Color.WHITE));
                g.add(Theme.texte(op.date.format(Format.DATE), 12, Font.PLAIN, Theme.GRIS_CLAIR));
                l.add(g, BorderLayout.WEST);
                l.add(Theme.texte((sortie ? "−" : "+") + Format.nombre(op.montant), 14, Font.BOLD,
                        sortie ? Theme.ROUGE_CLAIR : Theme.VERT_CLAIR), BorderLayout.EAST);
                l.setAlignmentX(LEFT_ALIGNMENT);
                l.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
                derniers.add(l);
                if (++n == 4) break;
            }
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
        apercu();
        revalidate();
        repaint();
    }
}

/**
 * Virement en 3 etapes :
 *  1. on tape le num du beneficiaire
 *  2. le srv renvoie le nom du titulaire, on confirme que c'est la bonne personne
 *  3. on tape le mtt et on envoie
 */
class PageVirement extends FenetreBanque.Page {

    private int etape = 1;
    private String destinataire = null;
    private String nomDestinataire = null;

    private final JLabel[] etapes = {
            Theme.texte("1. Numéro du bénéficiaire", 14, Font.BOLD, Theme.GRIS),
            Theme.texte("2. Vérification du nom", 14, Font.BOLD, Theme.GRIS),
            Theme.texte("3. Montant", 14, Font.BOLD, Theme.GRIS)};
    private final JTextField numero = Theme.champ();
    private final JButton chercher = Theme.bouton("RECHERCHER", Theme.Genre.PLEIN);
    private final JPanel zoneNom = new JPanel(new BorderLayout(12, 0));
    private final JLabel nomTrouve = Theme.texte("", 19, Font.BOLD, Theme.TEXTE);
    private final JPanel zoneMontant = Theme.colonne();
    private final JTextField montant = Theme.champMontant();
    private final JButton envoyer = Theme.bouton("ENVOYER", Theme.Genre.PLEIN);

    // recapitulatif
    private final JPanel recap = Theme.colonne();

    public PageVirement(FenetreBanque f) {
        super(f);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(36, 56, 36, 56));

        JPanel haut = Theme.colonne();
        haut.add(Theme.titre("Virement"));
        haut.add(Theme.espace(4));
        haut.add(Theme.sousTitre("Envoyez de l'argent vers le coffre d'un autre client."));
        haut.add(Theme.espace(20));
        JPanel barreEtapes = new JPanel(new GridLayout(1, 3));
        barreEtapes.setAlignmentX(LEFT_ALIGNMENT);
        barreEtapes.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        for (JLabel l : etapes) {
            l.setOpaque(true);
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(0xCFCAC0)), new EmptyBorder(12, 16, 12, 16)));
            barreEtapes.add(l);
        }
        haut.add(barreEtapes);
        haut.add(Theme.espace(22));
        add(haut, BorderLayout.NORTH);

        // formulaire
        JPanel form = Theme.bloc();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        JPanel ligneNumero = new JPanel(new BorderLayout(12, 0));
        ligneNumero.setOpaque(false);
        ligneNumero.add(numero, BorderLayout.CENTER);
        ligneNumero.add(chercher, BorderLayout.EAST);
        chercher.addActionListener(e -> chercher());
        numero.addActionListener(e -> chercher());
        form.add(Theme.avecLibelle("Numéro de compte du bénéficiaire (14 chiffres)", ligneNumero));
        form.add(Theme.espace(14));

        // etape 2 : le nom renvoye par le srv
        zoneNom.setBackground(new Color(0xEAF2EC));
        zoneNom.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.VERT, 2), new EmptyBorder(12, 16, 12, 16)));
        JPanel textes = Theme.colonne();
        textes.add(Theme.texte("Le serveur a trouvé ce titulaire :", 12.5f, Font.PLAIN, Theme.VERT));
        textes.add(nomTrouve);
        zoneNom.add(textes, BorderLayout.CENTER);
        JPanel ouiNon = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        ouiNon.setOpaque(false);
        JButton oui = Theme.bouton("OUI, C'EST LUI / ELLE", Theme.Genre.PLEIN);
        oui.addActionListener(e -> confirmer());
        JButton non = Theme.bouton("NON", Theme.Genre.CONTOUR);
        non.addActionListener(e -> recommencer());
        ouiNon.add(oui);
        ouiNon.add(non);
        zoneNom.add(ouiNon, BorderLayout.EAST);
        zoneNom.setAlignmentX(LEFT_ALIGNMENT);
        zoneNom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        form.add(zoneNom);
        form.add(Theme.espace(18));

        // etape 3 : le mtt
        zoneMontant.setAlignmentX(LEFT_ALIGNMENT);
        montant.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        montant.addActionListener(e -> envoyer());
        zoneMontant.add(Theme.avecLibelle("Montant à envoyer (DA)", montant));
        zoneMontant.add(Theme.espace(20));
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        boutons.setOpaque(false);
        boutons.setAlignmentX(LEFT_ALIGNMENT);
        envoyer.addActionListener(e -> envoyer());
        JButton retour = Theme.bouton("RETOUR", Theme.Genre.CONTOUR);
        retour.addActionListener(e -> recommencer());
        boutons.add(envoyer);
        boutons.add(Box.createHorizontalStrut(12));
        boutons.add(retour);
        zoneMontant.add(boutons);
        form.add(zoneMontant);

        // recapitulatif acier a droite
        JPanel droite = Theme.blocSombre(380);
        droite.setLayout(new BorderLayout());
        droite.add(recap, BorderLayout.NORTH);

        JPanel centre = new JPanel(new BorderLayout(28, 0));
        centre.setOpaque(false);
        JPanel a = new JPanel(new BorderLayout());
        a.setOpaque(false);
        a.add(form, BorderLayout.NORTH);
        centre.add(a, BorderLayout.CENTER);
        JPanel b = new JPanel(new BorderLayout());
        b.setOpaque(false);
        b.add(droite, BorderLayout.NORTH);
        centre.add(b, BorderLayout.EAST);
        add(centre, BorderLayout.CENTER);
    }

    private void chercher() {
        try {
            String n = numero.getText().replaceAll("\\s", "");
            if (n.equals(f.numero)) throw new BanqueException("C'est votre propre numéro de compte.");
            nomDestinataire = f.banque.nomDuTitulaire(n);
            destinataire = n;
            etape = 2;
            miseAJour();
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
    }

    private void confirmer() {
        etape = 3;
        miseAJour();
        montant.requestFocusInWindow();
    }

    private void recommencer() {
        etape = 1;
        destinataire = null;
        nomDestinataire = null;
        montant.setText("");
        miseAJour();
    }

    private void envoyer() {
        if (etape != 3) return;
        try {
            double m = Format.lireMontant(montant.getText());
            int ok = JOptionPane.showConfirmDialog(this, "Envoyer " + Format.argent(m) + " à " + nomDestinataire + " ?",
                    "Confirmer le virement", JOptionPane.YES_NO_OPTION);
            if (ok != JOptionPane.YES_OPTION) return;
            double solde = f.banque.virement(f.numero, destinataire, m);
            Theme.info(this, "Virement effectué !\n" + Format.argent(m) + " envoyés à " + nomDestinataire
                    + ".\nNouveau solde : " + Format.argent(solde));
            numero.setText("");
            recommencer();
            f.apresOperation();
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
    }

    /** Affiche ce qu'il faut selon l'etape. */
    private void miseAJour() {
        for (int i = 0; i < 3; i++) {
            boolean faite = i + 1 < etape, active = i + 1 == etape;
            etapes[i].setBackground(active ? Theme.ACIER : Theme.BETON_CLAIR);
            etapes[i].setForeground(active ? Color.WHITE : faite ? Theme.VERT : Theme.GRIS);
            String t = etapes[i].getText().replace("• ", "");
            etapes[i].setText(faite ? "• " + t : t);
        }
        numero.setEditable(etape == 1);
        chercher.setVisible(etape == 1);
        nomTrouve.setText(nomDestinataire == null ? "" : nomDestinataire);
        zoneNom.setVisible(etape == 2);
        zoneMontant.setVisible(etape == 3);

        recap.removeAll();
        recap.add(Theme.etiquette("Récapitulatif"));
        recap.add(Theme.espace(14));
        recap.add(Theme.texte(f.compte.nomComplet(), 15, Font.BOLD, Color.WHITE));
        recap.add(Theme.texte(Format.numero(f.numero), 12, Font.PLAIN, Theme.GRIS_CLAIR));
        recap.add(Theme.texte("   ↓", 18, Font.BOLD, Theme.LAITON));
        recap.add(Theme.texte(nomDestinataire == null ? "Bénéficiaire ?" : nomDestinataire, 15, Font.BOLD, Color.WHITE));
        recap.add(Theme.texte(destinataire == null ? " " : Format.numero(destinataire), 12, Font.PLAIN, Theme.GRIS_CLAIR));
        recap.add(Theme.espace(18));
        recap.add(Theme.ligne("Votre solde", Format.argent(f.compte.solde), true));
        recap.add(Theme.ligne("Frais", "0,00 DA", true));
        revalidate();
        repaint();
    }

    @Override
    public void actualiser() {
        miseAJour();
    }
}

/** Consultation du cpt : infos personnelles + releve de cpt complet. */
class PageHistorique extends FenetreBanque.Page {

    private final JPanel infos = Theme.colonne();
    private final DefaultTableModel modele = new DefaultTableModel(
            new String[]{"Date", "Opération", "Débit (DA)", "Crédit (DA)", "Solde après (DA)"}, 0) {
        @Override
        public boolean isCellEditable(int l, int c) {
            return false;
        }
    };

    public PageHistorique(FenetreBanque f) {
        super(f);
        setLayout(new BorderLayout(28, 0));
        setBorder(new EmptyBorder(36, 56, 36, 56));

        JPanel haut = Theme.colonne();
        haut.add(Theme.titre("Mon compte et relevé"));
        haut.add(Theme.espace(4));
        haut.add(Theme.sousTitre("Vos informations personnelles et toutes les opérations de votre coffre."));
        haut.add(Theme.espace(22));
        add(haut, BorderLayout.NORTH);

        // infos personnelles (bloc acier a gauche)
        JPanel gauche = Theme.blocSombre(360);
        gauche.setLayout(new BorderLayout());
        gauche.add(infos, BorderLayout.NORTH);
        JPanel g = new JPanel(new BorderLayout());
        g.setOpaque(false);
        g.add(gauche, BorderLayout.NORTH);
        add(g, BorderLayout.WEST);

        // releve (tableau)
        JTable table = new JTable(modele);
        table.setRowHeight(36);
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.LIGNE);
        table.setSelectionBackground(new Color(0xEDE6D8));
        table.setSelectionForeground(Theme.TEXTE);
        table.setFont(Theme.police(Font.PLAIN, 14));
        table.setFillsViewportHeight(true);
        table.getTableHeader().setFont(Theme.police(Font.BOLD, 12));
        table.getTableHeader().setBackground(Theme.ACIER);
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setPreferredSize(new Dimension(100, 38));
        table.getTableHeader().setReorderingAllowed(false);
        table.getColumnModel().getColumn(0).setPreferredWidth(150);
        table.getColumnModel().getColumn(1).setPreferredWidth(280);

        // couleurs : debit en rouge, credit en vert, mtts alignes a droite
        DefaultTableCellRenderer rendu = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int l, int c) {
                super.getTableCellRendererComponent(t, v, sel, foc, l, c);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                setHorizontalAlignment(c >= 2 ? RIGHT : LEFT);
                setForeground(c == 2 ? Theme.ROUGE : c == 3 ? Theme.VERT : c == 4 ? Theme.GRIS : Theme.TEXTE);
                if (!sel) setBackground(l % 2 == 0 ? Color.WHITE : Theme.BETON_CLAIR);
                return this;
            }
        };
        for (int i = 0; i < 5; i++) table.getColumnModel().getColumn(i).setCellRenderer(rendu);

        JScrollPane defil = new JScrollPane(table);
        defil.setBorder(BorderFactory.createLineBorder(Theme.LIGNE));
        add(defil, BorderLayout.CENTER);
    }

    @Override
    public void actualiser() {
        Compte c = f.compte;
        infos.removeAll();
        infos.add(Theme.etiquette("Informations personnelles"));
        infos.add(Theme.espace(10));
        infos.add(Theme.ligne("Nom", c.nom.toUpperCase(), true));
        infos.add(Theme.ligne("Prénom", c.prenom, true));
        infos.add(Theme.ligne("Né(e) le", c.dateNaissance.format(Format.DATE) + "  (" + c.getAge() + " ans)", true));
        infos.add(Theme.ligne("Téléphone", vide(c.telephone), true));
        infos.add(Theme.ligne("E-mail", vide(c.email), true));
        infos.add(Theme.ligne("Salaire", Format.argent(c.salaire), true));
        infos.add(Theme.espace(18));
        infos.add(Theme.etiquette("Compte"));
        infos.add(Theme.espace(6));
        infos.add(Theme.ligne("Numéro", Format.numero(c.numero), true));
        infos.add(Theme.ligne("Ouvert le", c.dateOuverture.format(Format.DATE), true));
        infos.add(Theme.ligne("Carte", c.carteBloquee ? "Bloquée" : "Active", true));
        infos.add(Theme.espace(14));
        infos.add(Theme.texte("Solde", 13, Font.PLAIN, Theme.GRIS_CLAIR));
        infos.add(Theme.texte(Format.argent(c.solde), 26, Font.BOLD, Theme.LAITON_CLAIR));

        modele.setRowCount(0);
        try {
            List<Operation> ops = f.banque.historique(f.numero);
            for (Operation op : ops) {
                String montant = Format.nombre(op.montant);
                modele.addRow(new Object[]{
                        op.date.format(Format.DATE_HEURE), op.libelle,
                        op.estUneSortie() ? montant : "", op.estUneSortie() ? "" : montant,
                        Format.nombre(op.soldeApres)});
            }
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
        revalidate();
        repaint();
    }

    private static String vide(String s) {
        return s == null || s.isEmpty() ? "—" : s;
    }
}

/**
 * Credit bancaire. Tous les calculs sont faits par le srv :
 * la page affiche slt les resultats (max, nb d'ech, mtt d'une ech).
 */
class PageCredit extends FenetreBanque.Page {

    private final JLabel maximum = Theme.texte("", 34, Font.BOLD, Theme.TEXTE);
    private final JLabel sousMaximum = Theme.texte("", 14, Font.PLAIN, Theme.GRIS);
    private final JPanel formulaire = Theme.colonne();
    private final JTextField montant = Theme.champMontant();
    private final JPanel reponse = new JPanel(new BorderLayout());
    private final JButton accepter = Theme.bouton("ACCEPTER CE CRÉDIT", Theme.Genre.PLEIN);
    private final JPanel enCours = Theme.colonne();
    private double montantVerifie = 0;

    public PageCredit(FenetreBanque f) {
        super(f);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(36, 56, 36, 56));

        JPanel haut = Theme.colonne();
        haut.add(Theme.titre("Crédit bancaire"));
        haut.add(Theme.espace(4));
        haut.add(Theme.sousTitre("Le crédit est réservé aux clients de moins de " + BanqueImpl.AGE_MAX_CREDIT + " ans."));
        haut.add(Theme.espace(24));
        add(haut, BorderLayout.NORTH);

        // demande de credit
        JPanel bloc = Theme.bloc();
        bloc.setLayout(new BoxLayout(bloc, BoxLayout.Y_AXIS));
        bloc.add(Theme.etiquette("Vous pouvez emprunter jusqu'à"));
        bloc.add(Theme.espace(4));
        bloc.add(maximum);
        bloc.add(sousMaximum);
        bloc.add(Theme.espace(24));

        formulaire.setAlignmentX(LEFT_ALIGNMENT);
        JPanel ligne = new JPanel(new BorderLayout(12, 0));
        ligne.setOpaque(false);
        ligne.add(montant, BorderLayout.CENTER);
        JButton verifier = Theme.bouton("VÉRIFIER", Theme.Genre.CONTOUR);
        verifier.addActionListener(e -> verifier());
        montant.addActionListener(e -> verifier());
        ligne.add(verifier, BorderLayout.EAST);
        formulaire.add(Theme.avecLibelle("Montant souhaité (DA)", ligne));
        formulaire.add(Theme.espace(16));
        reponse.setOpaque(false);
        reponse.setAlignmentX(LEFT_ALIGNMENT);
        formulaire.add(reponse);
        formulaire.add(Theme.espace(16));
        accepter.setAlignmentX(LEFT_ALIGNMENT);
        accepter.addActionListener(e -> accepter());
        formulaire.add(accepter);
        bloc.add(formulaire);

        // credit en cours (bloc acier)
        JPanel droite = Theme.blocSombre(400);
        droite.setLayout(new BorderLayout());
        droite.add(enCours, BorderLayout.NORTH);

        JPanel centre = new JPanel(new BorderLayout(28, 0));
        centre.setOpaque(false);
        JPanel a = new JPanel(new BorderLayout());
        a.setOpaque(false);
        a.add(bloc, BorderLayout.NORTH);
        centre.add(a, BorderLayout.CENTER);
        JPanel b = new JPanel(new BorderLayout());
        b.setOpaque(false);
        b.add(droite, BorderLayout.NORTH);
        centre.add(b, BorderLayout.EAST);
        add(centre, BorderLayout.CENTER);
    }

    /** Demande au srv si le mtt est accorde (fonction booleenne) et affiche la reponse. */
    private void verifier() {
        reponse.removeAll();
        montantVerifie = 0;
        accepter.setVisible(false);
        try {
            double m = Format.lireMontant(montant.getText());
            boolean ok = f.banque.creditAccorde(f.numero, m);
            JPanel boite = Theme.colonne();
            boite.setOpaque(true);
            if (ok) {
                int n = f.banque.nombreEcheances(f.numero);
                double echeance = BanqueImpl.mensualite(m, n);
                boite.setBackground(new Color(0xEAF2EC));
                boite.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.VERT, 2), new EmptyBorder(14, 16, 14, 16)));
                boite.add(Theme.texte("Crédit accordé", 17, Font.BOLD, Theme.VERT));
                boite.add(Theme.espace(8));
                boite.add(Theme.ligne("Nombre d'échéances", n + " mois", false));
                boite.add(Theme.ligne("Montant de chaque échéance", Format.argent(echeance), false));
                montantVerifie = m;
                accepter.setVisible(true);
            } else {
                boite.setBackground(new Color(0xF6E3DE));
                boite.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.ROUGE, 2), new EmptyBorder(14, 16, 14, 16)));
                boite.add(Theme.texte("Crédit refusé", 17, Font.BOLD, Theme.ROUGE));
                boite.add(Theme.espace(6));
                double max = f.banque.creditMaximum(f.numero);
                boite.add(Theme.texte(max > 0
                        ? "Le maximum que vous pouvez emprunter est " + Format.argent(max) + "."
                        : "Vous n'avez pas droit au crédit.", 14, Font.PLAIN, Theme.TEXTE));
            }
            boite.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));
            reponse.add(boite, BorderLayout.CENTER);
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
        revalidate();
        repaint();
    }

    private void accepter() {
        try {
            Credit cr = f.banque.accepterCredit(f.numero, montantVerifie);
            Theme.info(this, "Votre crédit de " + Format.argent(cr.montant) + " est accordé.\n"
                    + "L'argent a été versé sur votre compte.\n\n"
                    + cr.nbEcheances + " échéances de " + Format.argent(cr.mensualite) + ".");
            montant.setText("");
            f.apresOperation();
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
    }

    private void payer() {
        try {
            Credit cr = f.banque.payerEcheance(f.numero);
            Theme.info(this, cr == null ? "Dernière échéance payée : votre crédit est entièrement remboursé !"
                    : "Echéance payée. Il reste " + cr.echeancesRestantes + " échéances ("
                    + Format.argent(cr.resteAPayer) + ").");
            f.apresOperation();
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
    }

    @Override
    public void actualiser() {
        reponse.removeAll();
        accepter.setVisible(false);
        enCours.removeAll();
        try {
            double max = f.banque.creditMaximum(f.numero);
            Credit cr = f.banque.creditEnCours(f.numero);
            if (max <= 0) {
                maximum.setText("0,00 DA");
                sousMaximum.setText("Désolé, le crédit est réservé aux clients de moins de " + BanqueImpl.AGE_MAX_CREDIT + " ans.");
            } else {
                maximum.setText(Format.argent(max));
                sousMaximum.setText("Remboursable en " + f.banque.nombreEcheances(f.numero) + " échéances mensuelles.");
            }
            formulaire.setVisible(max > 0 && cr == null);
            if (cr != null) {
                sousMaximum.setText("Vous avez déjà un crédit en cours : remboursez-le avant d'en demander un autre.");
            }

            enCours.add(Theme.etiquette("Mon crédit en cours"));
            enCours.add(Theme.espace(12));
            if (cr == null) {
                enCours.add(Theme.texte("Aucun crédit en cours.", 15, Font.PLAIN, Theme.GRIS_CLAIR));
            } else {
                enCours.add(Theme.texte(Format.argent(cr.resteAPayer), 30, Font.BOLD, Theme.LAITON_CLAIR));
                enCours.add(Theme.texte("reste à payer", 13, Font.PLAIN, Theme.GRIS_CLAIR));
                enCours.add(Theme.espace(16));
                JProgressBar barre = new JProgressBar(0, cr.nbEcheances);
                barre.setValue(cr.nbEcheances - cr.echeancesRestantes);
                barre.setForeground(Theme.LAITON);
                barre.setBackground(Theme.ACIER_2);
                barre.setBorderPainted(false);
                barre.setAlignmentX(LEFT_ALIGNMENT);
                barre.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
                barre.setPreferredSize(new Dimension(100, 10));
                enCours.add(barre);
                enCours.add(Theme.espace(10));
                enCours.add(Theme.ligne("Montant emprunté", Format.argent(cr.montant), true));
                enCours.add(Theme.ligne("Montant d'une échéance", Format.argent(cr.mensualite), true));
                enCours.add(Theme.ligne("Echéances restantes", cr.echeancesRestantes + " / " + cr.nbEcheances, true));
                enCours.add(Theme.ligne("Début du crédit", cr.dateDebut.format(Format.DATE), true));
                enCours.add(Theme.espace(20));
                JButton payer = Theme.bouton("PAYER UNE ÉCHÉANCE", Theme.Genre.PLEIN);
                payer.setAlignmentX(LEFT_ALIGNMENT);
                payer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
                payer.addActionListener(e -> payer());
                enCours.add(payer);
            }
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
        revalidate();
        repaint();
    }
}

/** Taux de change (Euro, Dinar, Dollar) + petit convertisseur. */
class PageDevises extends FenetreBanque.Page {

    private final JPanel tableau = Theme.colonne();
    private final JTextField montant = Theme.champ();
    private final JComboBox<String> de = new JComboBox<>(new String[]{"DZD", "EUR", "USD"});
    private final JComboBox<String> vers = new JComboBox<>(new String[]{"EUR", "USD", "DZD"});
    private final JLabel resultat = Theme.texte(" ", 34, Font.BOLD, Theme.LAITON_CLAIR);
    private final JLabel detail = Theme.texte(" ", 13, Font.PLAIN, Theme.GRIS_CLAIR);

    /** Combien de dinars pr 1 unite (le dinar vaut 1). */
    private Map<String, Double> taux = new LinkedHashMap<>();

    private static final Map<String, String> NOMS = new LinkedHashMap<>();
    static {
        NOMS.put("EUR", "Euro");
        NOMS.put("USD", "Dollar américain");
        NOMS.put("DZD", "Dinar algérien");
    }

    public PageDevises(FenetreBanque f) {
        super(f);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(36, 56, 36, 56));

        JPanel haut = Theme.colonne();
        haut.add(Theme.titre("Taux de change"));
        haut.add(Theme.espace(4));
        haut.add(Theme.sousTitre("Cours du jour fixés par la banque."));
        haut.add(Theme.espace(24));
        add(haut, BorderLayout.NORTH);

        JPanel bloc = Theme.bloc();
        bloc.setLayout(new BorderLayout());
        bloc.add(tableau, BorderLayout.NORTH);

        // convertisseur (bloc acier)
        JPanel conv = Theme.blocSombre(400);
        conv.setLayout(new BoxLayout(conv, BoxLayout.Y_AXIS));
        conv.add(Theme.etiquette("Convertisseur"));
        conv.add(Theme.espace(16));
        montant.setText("10000");
        montant.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        conv.add(blanc(Theme.avecLibelle("Montant", montant)));
        conv.add(Theme.espace(12));
        JPanel choix = new JPanel(new GridLayout(1, 3, 8, 0));
        choix.setOpaque(false);
        choix.setAlignmentX(LEFT_ALIGNMENT);
        choix.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        de.setFont(Theme.police(Font.BOLD, 15));
        vers.setFont(Theme.police(Font.BOLD, 15));
        de.addActionListener(e -> convertir());
        vers.addActionListener(e -> convertir());
        choix.add(de);
        JLabel fleche = Theme.texte("→", 20, Font.BOLD, Theme.LAITON);
        fleche.setHorizontalAlignment(SwingConstants.CENTER);
        choix.add(fleche);
        choix.add(vers);
        conv.add(choix);
        conv.add(Theme.espace(22));
        conv.add(Theme.texte("Résultat", 13, Font.PLAIN, Theme.GRIS_CLAIR));
        conv.add(resultat);
        conv.add(detail);
        montant.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { convertir(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { convertir(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { convertir(); }
        });

        JPanel centre = new JPanel(new BorderLayout(28, 0));
        centre.setOpaque(false);
        JPanel a = new JPanel(new BorderLayout());
        a.setOpaque(false);
        a.add(bloc, BorderLayout.NORTH);
        centre.add(a, BorderLayout.CENTER);
        JPanel b = new JPanel(new BorderLayout());
        b.setOpaque(false);
        b.add(conv, BorderLayout.NORTH);
        centre.add(b, BorderLayout.EAST);
        add(centre, BorderLayout.CENTER);
    }

    private static JComponent blanc(JPanel p) {
        ((JLabel) ((BorderLayout) p.getLayout()).getLayoutComponent(BorderLayout.NORTH)).setForeground(Theme.GRIS_CLAIR);
        return p;
    }

    private void convertir() {
        try {
            double m = Format.lireMontant(montant.getText());
            String d = (String) de.getSelectedItem(), v = (String) vers.getSelectedItem();
            double r = m * taux.get(d) / taux.get(v);
            resultat.setText(Format.nombre(r) + " " + v);
            detail.setText("1 " + v + " = " + Format.nombre(taux.get(v) / taux.get(d)) + " " + d);
        } catch (Exception e) {
            resultat.setText(" ");
            detail.setText("Tapez un montant.");
        }
    }

    @Override
    public void actualiser() {
        tableau.removeAll();
        try {
            taux = new LinkedHashMap<>(f.banque.tauxDeChange());
            taux.put("DZD", 1.0);
        } catch (Exception e) {
            Theme.erreur(this, e);
            return;
        }
        // en-tete
        tableau.add(ligne("Devise", "1 unité =", "Votre solde", true));
        for (Map.Entry<String, Double> t : taux.entrySet()) {
            if (t.getKey().equals("DZD")) continue;
            tableau.add(ligne(t.getKey() + "   " + NOMS.getOrDefault(t.getKey(), ""),
                    Format.argent(t.getValue()),
                    Format.nombre(f.compte.solde / t.getValue()) + " " + t.getKey(), false));
        }
        tableau.add(ligne("DZD   Dinar algérien", "1,00 DA", Format.argent(f.compte.solde), false));
        convertir();
        revalidate();
        repaint();
    }

    private static JPanel ligne(String a, String b, String c, boolean entete) {
        JPanel p = new JPanel(new GridLayout(1, 3));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, entete ? 2 : 1, 0, entete ? Theme.ACIER : Theme.LIGNE),
                new EmptyBorder(14, 4, 14, 4)));
        Font fo = Theme.police(entete ? Font.BOLD : Font.PLAIN, entete ? 12.5f : 16);
        JLabel la = Theme.texte(a, 16, entete ? Font.BOLD : Font.BOLD, entete ? Theme.GRIS : Theme.TEXTE);
        if (entete) la.setFont(fo);
        JLabel lb = Theme.texte(b, 16, Font.PLAIN, entete ? Theme.GRIS : Theme.TEXTE);
        lb.setFont(fo);
        lb.setHorizontalAlignment(SwingConstants.RIGHT);
        JLabel lc = Theme.texte(c, 16, Font.BOLD, entete ? Theme.GRIS : Theme.LAITON);
        if (entete) lc.setFont(fo);
        lc.setHorizontalAlignment(SwingConstants.RIGHT);
        p.add(la);
        p.add(lb);
        p.add(lc);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        return p;
    }
}

/** Aide : messagerie avc le banquier + blocage de la carte en cas de vol. */
class PageAide extends FenetreBanque.Page {

    private final JPanel conversation = Theme.colonne();
    private final JScrollPane defil;
    private final JTextArea saisie = new JTextArea(3, 20);
    private final JPanel carte = Theme.colonne();

    public PageAide(FenetreBanque f) {
        super(f);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(36, 56, 36, 56));

        JPanel haut = Theme.colonne();
        haut.add(Theme.titre("Aide"));
        haut.add(Theme.espace(4));
        haut.add(Theme.sousTitre("Écrivez à votre banquier ou bloquez votre carte si on vous l'a volée."));
        haut.add(Theme.espace(24));
        add(haut, BorderLayout.NORTH);

        // messagerie
        JPanel bloc = Theme.bloc();
        bloc.setLayout(new BorderLayout(0, 14));
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.add(Theme.etiquette("Messagerie avec votre banquier"), BorderLayout.WEST);
        JButton actualiser = Theme.bouton("Actualiser", Theme.Genre.LIEN);
        actualiser.addActionListener(e -> actualiser());
        entete.add(actualiser, BorderLayout.EAST);
        bloc.add(entete, BorderLayout.NORTH);

        conversation.setOpaque(true);
        conversation.setBackground(Color.WHITE);
        conversation.setBorder(new EmptyBorder(12, 12, 12, 12));
        JPanel haut2 = new JPanel(new BorderLayout());
        haut2.setBackground(Color.WHITE);
        haut2.add(conversation, BorderLayout.NORTH);
        defil = new JScrollPane(haut2);
        defil.setBorder(BorderFactory.createLineBorder(Theme.LIGNE));
        defil.getVerticalScrollBar().setUnitIncrement(16);
        bloc.add(defil, BorderLayout.CENTER);

        JPanel envoi = new JPanel(new BorderLayout(12, 0));
        envoi.setOpaque(false);
        saisie.setLineWrap(true);
        saisie.setWrapStyleWord(true);
        saisie.setFont(Theme.police(Font.PLAIN, 14));
        saisie.setBorder(Theme.bordureChamp(new Color(0xCFCAC0)));
        envoi.add(saisie, BorderLayout.CENTER);
        JButton envoyer = Theme.bouton("ENVOYER", Theme.Genre.PLEIN);
        envoyer.addActionListener(e -> envoyer());
        envoi.add(envoyer, BorderLayout.EAST);
        bloc.add(envoi, BorderLayout.SOUTH);

        // ma carte (bloc acier)
        JPanel droite = Theme.blocSombre(380);
        droite.setLayout(new BorderLayout());
        droite.add(carte, BorderLayout.NORTH);

        JPanel centre = new JPanel(new BorderLayout(28, 0));
        centre.setOpaque(false);
        centre.add(bloc, BorderLayout.CENTER);
        JPanel b = new JPanel(new BorderLayout());
        b.setOpaque(false);
        b.add(droite, BorderLayout.NORTH);
        centre.add(b, BorderLayout.EAST);
        add(centre, BorderLayout.CENTER);
    }

    private void envoyer() {
        try {
            f.banque.envoyerMessage(f.numero, "CLIENT", saisie.getText());
            saisie.setText("");
            actualiser();
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
    }

    private void bloquer() {
        int ok = JOptionPane.showConfirmDialog(this,
                "Bloquer votre carte ?\nLes retraits et les virements seront impossibles\n"
                        + "jusqu'à ce que votre banquier la débloque.",
                "Bloquer ma carte", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;
        try {
            f.banque.bloquerCarte(f.numero, true);
            Theme.info(this, "Votre carte est bloquée.");
            f.apresOperation();
        } catch (Exception e) {
            Theme.erreur(this, e);
        }
    }

    @Override
    public void actualiser() {
        // conversation : bulles a droite pr le clt, a gauche pr la banque
        conversation.removeAll();
        try {
            List<Message> msgs = f.banque.messages(f.numero);
            if (msgs.isEmpty())
                conversation.add(Theme.texte("Aucun message. Posez votre question ci-dessous.", 14, Font.PLAIN, Theme.GRIS));
            for (Message m : msgs) conversation.add(bulle(m));
        } catch (Exception e) {
            Theme.erreur(this, e);
        }

        // carte
        boolean bloquee = f.compte.carteBloquee;
        carte.removeAll();
        carte.add(Theme.etiquette("Ma carte bancaire"));
        carte.add(Theme.espace(14));
        carte.add(new MiniCarte(f.compte.nomComplet().toUpperCase(), f.numero, bloquee));
        carte.add(Theme.espace(16));
        JLabel etat = Theme.texte(bloquee ? "•  Carte bloquée" : "•  Carte active", 15, Font.BOLD,
                bloquee ? Theme.ROUGE_CLAIR : Theme.VERT_CLAIR);
        carte.add(etat);
        carte.add(Theme.espace(8));
        carte.add(Theme.texte(bloquee
                ? "<html>Retraits et virements impossibles.<br>Écrivez à votre banquier pour la débloquer.</html>"
                : "<html>Carte perdue ou volée ?<br>Bloquez-la tout de suite.</html>", 13, Font.PLAIN, Theme.GRIS_CLAIR));
        carte.add(Theme.espace(18));
        if (!bloquee) {
            JButton b = Theme.bouton("BLOQUER MA CARTE", Theme.Genre.DANGER);
            b.setAlignmentX(LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
            b.addActionListener(e -> bloquer());
            carte.add(b);
        }
        carte.add(Theme.espace(26));
        carte.add(Theme.etiquette("Nous contacter"));
        carte.add(Theme.espace(8));
        carte.add(Theme.ligne("Téléphone", "021 00 00 00", true));
        carte.add(Theme.ligne("E-mail", "contact@banque-sid.dz", true));
        carte.add(Theme.ligne("Horaires", "8h – 17h", true));

        revalidate();
        repaint();
        SwingUtilities.invokeLater(() -> defil.getVerticalScrollBar().setValue(defil.getVerticalScrollBar().getMaximum()));
    }

    private JPanel bulle(Message m) {
        boolean client = m.auteur.equals("CLIENT");
        JPanel ligne = new JPanel(new FlowLayout(client ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 4));
        ligne.setOpaque(false);
        JPanel b = Theme.colonne();
        b.setOpaque(true);
        b.setBackground(client ? Theme.ACIER : Theme.BETON);
        b.setBorder(new EmptyBorder(10, 14, 10, 14));
        b.add(Theme.texte("<html><div style='width:330px'>" + echapper(m.texte) + "</div></html>", 14, Font.PLAIN,
                client ? Color.WHITE : Theme.TEXTE));
        b.add(Theme.espace(4));
        b.add(Theme.texte((client ? "Vous" : "Votre banquier") + " · " + m.date.format(Format.DATE_HEURE), 11,
                Font.PLAIN, client ? Theme.GRIS_CLAIR : Theme.GRIS));
        ligne.add(b);
        ligne.setAlignmentX(LEFT_ALIGNMENT);
        return ligne;
    }

    /** Evite que du HTML tape ds un msg soit interprete par Swing. */
    private static String echapper(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }

    /** Petite carte bancaire dessinee. */
    private static class MiniCarte extends JComponent {
        private final String nom, numero;
        private final boolean bloquee;

        MiniCarte(String nom, String numero, boolean bloquee) {
            this.nom = nom;
            this.numero = numero;
            this.bloquee = bloquee;
            setPreferredSize(new Dimension(320, 190));
            setMaximumSize(new Dimension(320, 190));
            setAlignmentX(LEFT_ALIGNMENT);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, new Color(0x4A5462), 320, 190, new Color(0x1F252C)));
            g.fillRoundRect(0, 0, 320, 190, 18, 18);
            g.setPaint(new GradientPaint(24, 30, Theme.LAITON_CLAIR, 70, 64, Theme.LAITON));
            g.fillRoundRect(24, 30, 46, 34, 7, 7);
            g.setFont(Theme.police(Font.BOLD, 14));
            g.setColor(new Color(0xF3F1EC));
            g.drawString("E-BANKING", 210, 52);
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 17));
            g.drawString(Format.numero(numero), 24, 122);
            g.setFont(Theme.police(Font.PLAIN, 12));
            g.setColor(Theme.GRIS_CLAIR);
            g.drawString(nom, 24, 160);
            if (bloquee) {
                g.setColor(new Color(0, 0, 0, 120));
                g.fillRoundRect(0, 0, 320, 190, 18, 18);
                g.setStroke(new BasicStroke(3));
                g.setColor(Theme.ROUGE_CLAIR);
                g.rotate(Math.toRadians(-8), 160, 95);
                g.drawRect(85, 74, 150, 40);
                g.setFont(Theme.police(Font.BOLD, 20));
                g.drawString("BLOQUÉE", 112, 102);
            }
        }
    }
}
