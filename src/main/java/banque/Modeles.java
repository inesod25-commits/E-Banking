package banque;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;

/**
 * Les objets echanges entre le srv et le clt (RMI).
 * Ils sont regroupes ici pr avoir moins de fichiers.
 * Dans les autres fichiers : import banque.Modeles.*;
 */
public class Modeles {

    /** Un cpt bancaire. Serializable pr voyager entre le srv et le clt (RMI). */
    public static class Compte implements Serializable {
        private static final long serialVersionUID = 1L;

        public String numero;          // 14 chiffres
        public String nom;
        public String prenom;
        public LocalDate dateNaissance;
        public String telephone;
        public String email;
        public double salaire;
        public double solde;
        public boolean carteBloquee;
        public LocalDate dateOuverture;

        /** Age du clt aujourd'hui (sert pr le credit). */
        public int getAge() {
            return Period.between(dateNaissance, LocalDate.now()).getYears();
        }

        public String nomComplet() {
            return prenom + " " + nom;
        }
    }

    /** Une ligne de l'historique du cpt. */
    public static class Operation implements Serializable {
        private static final long serialVersionUID = 1L;

        public String type;       // VERSEMENT, RETRAIT, VIREMENT_EMIS, VIREMENT_RECU, CREDIT, ECHEANCE
        public String libelle;
        public double montant;
        public double soldeApres;
        public LocalDateTime date;

        /** Vrai si l'argent sort du cpt. */
        public boolean estUneSortie() {
            return type.equals("RETRAIT") || type.equals("VIREMENT_EMIS") || type.equals("ECHEANCE");
        }
    }

    /** Un credit : mtt emprunte, nb d'ech et mtt de chaque ech. */
    public static class Credit implements Serializable {
        private static final long serialVersionUID = 1L;

        public double montant;
        public int nbEcheances;
        public double mensualite;
        public int echeancesRestantes;
        public double resteAPayer;
        public LocalDate dateDebut;
    }

    /** Un msg de la messagerie clt / banquier. */
    public static class Message implements Serializable {
        private static final long serialVersionUID = 1L;

        public String numero;     // cpt du clt concerne
        public String auteur;     // CLIENT ou BANQUE
        public String texte;
        public LocalDateTime date;
    }

    /** Erreur "metier" envoyee par le srv au clt (solde insuffisant, cpt inconnu...). */
    public static class BanqueException extends Exception {
        public BanqueException(String message) {
            super(message);
        }
    }
}
