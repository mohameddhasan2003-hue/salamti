-- =====================================================================
-- Salamti : schéma MySQL (MySQL 8.0.16+ ou MariaDB 10.5+)
-- Dérivé du diagramme de classes : table commune utilisateur et trois tables spécifiques.
-- =====================================================================
CREATE DATABASE IF NOT EXISTS salamti CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE salamti;

-- ---------- Organisation de la clinique ----------
CREATE TABLE service (
  id  BIGINT AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(100) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE specialite (
  id  BIGINT AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(100) NOT NULL UNIQUE
) ENGINE=InnoDB;

-- ---------- Utilisateurs (table commune + 3 tables spécifiques) ----------
CREATE TABLE utilisateur (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  nom           VARCHAR(80)  NOT NULL,
  prenom        VARCHAR(80)  NOT NULL,
  email         VARCHAR(150) NOT NULL UNIQUE,       -- email unique pour les trois rôles
  mot_de_passe  VARCHAR(255) NOT NULL,              -- mot de passe haché (BCrypt)
  telephone     VARCHAR(20),
  photo         VARCHAR(255),
  role          ENUM('ADMINISTRATEUR','MEDECIN','PATIENT') NOT NULL,
  actif         BOOLEAN      NOT NULL DEFAULT TRUE,
  date_creation DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_utilisateur_role (role)
) ENGINE=InnoDB;

CREATE TABLE administrateur (
  id BIGINT PRIMARY KEY,
  CONSTRAINT fk_admin_utilisateur FOREIGN KEY (id) REFERENCES utilisateur(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE medecin (
  id                 BIGINT PRIMARY KEY,
  specialite_id      BIGINT NOT NULL,
  service_id         BIGINT NOT NULL,
  duree_consultation INT    NOT NULL DEFAULT 30,    -- minutes
  CONSTRAINT fk_medecin_utilisateur FOREIGN KEY (id) REFERENCES utilisateur(id) ON DELETE CASCADE,
  CONSTRAINT fk_medecin_specialite  FOREIGN KEY (specialite_id) REFERENCES specialite(id),
  CONSTRAINT fk_medecin_service     FOREIGN KEY (service_id)    REFERENCES service(id),
  CONSTRAINT ck_medecin_duree CHECK (duree_consultation > 0)
) ENGINE=InnoDB;

CREATE TABLE patient (
  id             BIGINT PRIMARY KEY,
  date_naissance DATE,
  allergies      VARCHAR(500),
  CONSTRAINT fk_patient_utilisateur FOREIGN KEY (id) REFERENCES utilisateur(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE jeton_reinitialisation (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  utilisateur_id BIGINT       NOT NULL,
  jeton          VARCHAR(100) NOT NULL UNIQUE,
  expiration     DATETIME     NOT NULL,
  utilise        BOOLEAN      NOT NULL DEFAULT FALSE,
  CONSTRAINT fk_jeton_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------- Disponibilités du médecin ----------
CREATE TABLE disponibilite (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  medecin_id  BIGINT NOT NULL,
  date_dispo  DATE   NOT NULL,
  jour        ENUM('LUNDI','MARDI','MERCREDI','JEUDI','VENDREDI','SAMEDI','DIMANCHE') NULL,
  heure_debut TIME   NOT NULL,
  heure_fin   TIME   NOT NULL,
  actif       BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT fk_dispo_medecin FOREIGN KEY (medecin_id) REFERENCES medecin(id) ON DELETE CASCADE,
  CONSTRAINT ck_dispo_heures CHECK (heure_debut < heure_fin),
  INDEX idx_dispo_medecin_date (medecin_id, date_dispo)
) ENGINE=InnoDB;

-- ---------- Rendez-vous et ticket ----------
CREATE TABLE rendez_vous (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  patient_id  BIGINT NOT NULL,
  medecin_id  BIGINT NOT NULL,
  date_rdv    DATE   NOT NULL,
  heure_debut TIME   NOT NULL,
  heure_fin   TIME   NOT NULL,
  motif       VARCHAR(255),
  statut      ENUM('CONFIRME','ANNULE','TERMINE') NOT NULL DEFAULT 'CONFIRME',
  -- RG5 : un créneau ne peut être occupé qu'une fois. Un rendez-vous annulé libère le créneau (clé NULL).
  cle_creneau VARCHAR(40) GENERATED ALWAYS AS (
      IF(statut = 'ANNULE', NULL, CONCAT(medecin_id, '-', date_rdv, '-', heure_debut))
  ) STORED,
  CONSTRAINT fk_rdv_patient FOREIGN KEY (patient_id) REFERENCES patient(id),
  CONSTRAINT fk_rdv_medecin FOREIGN KEY (medecin_id) REFERENCES medecin(id),
  CONSTRAINT ck_rdv_heures CHECK (heure_debut < heure_fin),
  UNIQUE KEY uq_rdv_creneau (cle_creneau),
  INDEX idx_rdv_medecin_date (medecin_id, date_rdv),
  INDEX idx_rdv_patient_date (patient_id, date_rdv)
) ENGINE=InnoDB;

CREATE TABLE ticket (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  rendez_vous_id BIGINT      NOT NULL UNIQUE,       -- RG2 : un ticket par rendez-vous confirmé
  numero         VARCHAR(10) NOT NULL,              -- ex. A-014
  ordre_file     INT         NOT NULL,              -- RG3 : base du calcul de la position
  statut         ENUM('EN_ATTENTE','EN_COURS','TERMINE','ANNULE') NOT NULL DEFAULT 'EN_ATTENTE',
  date_emission  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_ticket_rdv FOREIGN KEY (rendez_vous_id) REFERENCES rendez_vous(id),
  INDEX idx_ticket_file (statut, ordre_file)
) ENGINE=InnoDB;

-- ---------- Consultation et prescription (saisies par le médecin) ----------
CREATE TABLE consultation (
  id                BIGINT AUTO_INCREMENT PRIMARY KEY,
  rendez_vous_id    BIGINT   NOT NULL UNIQUE,
  date_consultation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  motif             VARCHAR(255),
  examen_clinique   TEXT,
  diagnostic        VARCHAR(255) NOT NULL,
  notes             TEXT,
  CONSTRAINT fk_consultation_rdv FOREIGN KEY (rendez_vous_id) REFERENCES rendez_vous(id)
) ENGINE=InnoDB;

CREATE TABLE prescription (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  consultation_id BIGINT   NOT NULL UNIQUE,
  date_emission   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_prescription_consultation FOREIGN KEY (consultation_id) REFERENCES consultation(id)
) ENGINE=InnoDB;

CREATE TABLE ligne_prescription (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  prescription_id BIGINT       NOT NULL,
  medicament      VARCHAR(150) NOT NULL,
  posologie       VARCHAR(100) NOT NULL,
  duree           VARCHAR(50)  NOT NULL,
  CONSTRAINT fk_ligne_presc FOREIGN KEY (prescription_id) REFERENCES prescription(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------- Facturation (montants en DT, 3 décimales) ----------
CREATE TABLE facture (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  consultation_id BIGINT        NOT NULL UNIQUE,    -- RG4 : une facture par consultation
  numero          VARCHAR(20)   NOT NULL UNIQUE,    -- ex. F-0231
  date_emission   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  total           DECIMAL(10,3) NOT NULL DEFAULT 0,
  statut          ENUM('NON_PAYEE','PAYEE') NOT NULL DEFAULT 'NON_PAYEE',
  date_paiement   DATETIME NULL,
  paiement_par_id BIGINT   NULL,                    -- administrateur qui a enregistré le paiement
  CONSTRAINT fk_facture_consultation FOREIGN KEY (consultation_id) REFERENCES consultation(id),
  CONSTRAINT fk_facture_admin        FOREIGN KEY (paiement_par_id) REFERENCES administrateur(id),
  CONSTRAINT ck_facture_paiement CHECK (
       (statut = 'NON_PAYEE' AND date_paiement IS NULL AND paiement_par_id IS NULL)
    OR (statut = 'PAYEE'     AND date_paiement IS NOT NULL AND paiement_par_id IS NOT NULL)),
  INDEX idx_facture_statut (statut, date_emission)
) ENGINE=InnoDB;

CREATE TABLE ligne_facture (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  facture_id BIGINT        NOT NULL,
  libelle    VARCHAR(150)  NOT NULL,
  montant    DECIMAL(10,3) NOT NULL,
  CONSTRAINT fk_ligne_facture FOREIGN KEY (facture_id) REFERENCES facture(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------- Données de départ ----------
-- Services = départements de la clinique ; spécialités = domaines médicaux des médecins.
INSERT INTO service (nom) VALUES ('Consultations externes'),('Urgences'),('Radiologie'),('Hospitalisation');
INSERT INTO specialite (nom) VALUES ('Cardiologie'),('Médecine générale'),('Dermatologie'),('Pédiatrie');
