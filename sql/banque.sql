-- =====================================================================
--  E-Banking - base de données MySQL
--  A importer dans phpMyAdmin (WAMP) : onglet "Importer" ou "SQL".
-- =====================================================================

DROP DATABASE IF EXISTS ebanking;
CREATE DATABASE ebanking CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE ebanking;

-- Les comptes des clients
CREATE TABLE compte (
    numero          CHAR(14)     PRIMARY KEY,          -- 14 chiffres, donné par le serveur
    nom             VARCHAR(50)  NOT NULL,
    prenom          VARCHAR(50)  NOT NULL,
    date_naissance  DATE         NOT NULL,
    telephone       VARCHAR(20),
    email           VARCHAR(80),
    salaire         DOUBLE       NOT NULL,
    solde           DOUBLE       NOT NULL DEFAULT 0,
    mot_de_passe    CHAR(64)     NOT NULL,             -- empreinte SHA-256
    carte_bloquee   BOOLEAN      NOT NULL DEFAULT FALSE,
    date_ouverture  DATE         NOT NULL
);

-- L'historique : chaque versement, retrait, virement...
CREATE TABLE operation (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    numero      CHAR(14)     NOT NULL,
    type        VARCHAR(20)  NOT NULL,   -- VERSEMENT, RETRAIT, VIREMENT_EMIS, VIREMENT_RECU, CREDIT, ECHEANCE
    libelle     VARCHAR(120) NOT NULL,
    montant     DOUBLE       NOT NULL,
    solde_apres DOUBLE       NOT NULL,
    date_op     DATETIME     NOT NULL,
    FOREIGN KEY (numero) REFERENCES compte(numero)
);

-- Un seul crédit en cours par client
CREATE TABLE credit (
    numero              CHAR(14) PRIMARY KEY,
    montant             DOUBLE   NOT NULL,
    nb_echeances        INT      NOT NULL,
    mensualite          DOUBLE   NOT NULL,
    echeances_restantes INT      NOT NULL,
    reste_a_payer       DOUBLE   NOT NULL,
    date_debut          DATE     NOT NULL,
    FOREIGN KEY (numero) REFERENCES compte(numero)
);

-- Taux de change : combien de dinars pour 1 unité de la devise
CREATE TABLE taux_change (
    devise VARCHAR(3)  PRIMARY KEY,
    nom    VARCHAR(30) NOT NULL,
    taux   DOUBLE      NOT NULL
);

-- Messagerie entre le client et son banquier
CREATE TABLE message (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    numero    CHAR(14)    NOT NULL,
    auteur    VARCHAR(10) NOT NULL,     -- CLIENT ou BANQUE
    texte     VARCHAR(500) NOT NULL,
    date_msg  DATETIME    NOT NULL,
    FOREIGN KEY (numero) REFERENCES compte(numero)
);

INSERT INTO taux_change VALUES
    ('EUR', 'Euro',             152.00),
    ('USD', 'Dollar américain', 130.00);

-- Deux comptes de test. Mot de passe des deux : banque123
INSERT INTO compte VALUES
    ('20261001000001', 'Benali', 'Yacine', '1996-03-14', '0550 12 34 56', 'yacine.benali@mail.dz',
     85000, 250000, '82a19500f9629464598ab5a7e7e6a12e058bbcaebcaec872af18790124d7f711', FALSE, '2025-10-12'),
    ('20261001000002', 'Haddad', 'Sara',   '1990-07-02', '0661 98 76 54', 'sara.haddad@mail.dz',
     60000,  40000, '82a19500f9629464598ab5a7e7e6a12e058bbcaebcaec872af18790124d7f711', FALSE, '2025-11-03');

INSERT INTO operation (numero, type, libelle, montant, solde_apres, date_op) VALUES
    ('20261001000001', 'VERSEMENT',     'Dépôt à l''ouverture',          150000, 150000, '2025-10-12 12:00:00'),
    ('20261001000001', 'VERSEMENT',     'Versement',                      50000, 200000, '2026-11-12 08:40:00'),
    ('20261001000001', 'RETRAIT',       'Retrait',                         4500, 195500, '2026-11-20 17:58:00'),
    ('20261001000001', 'VERSEMENT',     'Versement',                      20000, 215500, '2026-11-25 10:20:00'),
    ('20261001000001', 'VIREMENT_EMIS', 'Virement à Sara Haddad',         12500, 203000, '2026-11-28 16:47:00'),
    ('20261001000001', 'VERSEMENT',     'Versement',                      40000, 243000, '2026-12-01 11:05:00'),
    ('20261001000001', 'RETRAIT',       'Retrait',                         8000, 235000, '2026-12-03 09:32:00'),
    ('20261001000001', 'VIREMENT_RECU', 'Virement de Sara Haddad',        15000, 250000, '2026-12-04 14:10:00'),
    ('20261001000002', 'VERSEMENT',     'Dépôt à l''ouverture',           42500,  42500, '2025-11-03 10:00:00'),
    ('20261001000002', 'VIREMENT_RECU', 'Virement de Yacine Benali',      12500,  55000, '2026-11-28 16:47:00'),
    ('20261001000002', 'VIREMENT_EMIS', 'Virement à Yacine Benali',       15000,  40000, '2026-12-04 14:10:00');

INSERT INTO message (numero, auteur, texte, date_msg) VALUES
    ('20261001000001', 'BANQUE', 'Bienvenue sur E-Banking ! Écrivez-nous ici si vous avez une question.', '2025-10-12 12:05:00');
