package com.salamti.mobile.api;

import java.util.List;

/** Tous les objets JSON échangés avec le serveur Spring Boot. */
public final class Modeles {

    private Modeles() {}

    // ---------- Authentification ----------
    public static class LoginRequest {
        public String email;
        public String motDePasse;
        public LoginRequest(String email, String motDePasse) {
            this.email = email;
            this.motDePasse = motDePasse;
        }
    }

    public static class RegisterRequest {
        public String nom, prenom, email, motDePasse, telephone, dateNaissance;
        public RegisterRequest(String nom, String prenom, String email, String motDePasse,
                               String telephone, String dateNaissance) {
            this.nom = nom;
            this.prenom = prenom;
            this.email = email;
            this.motDePasse = motDePasse;
            this.telephone = telephone;
            this.dateNaissance = dateNaissance;
        }
    }

    public static class AuthResponse {
        public String token, role, nom, prenom, email;
        public Long id;
    }

    public static class ForgotPasswordRequest {
        public String email;
        public ForgotPasswordRequest(String email) { this.email = email; }
    }

    public static class ResetPasswordRequest {
        public String jeton, nouveauMotDePasse;
        public ResetPasswordRequest(String jeton, String nouveauMotDePasse) {
            this.jeton = jeton;
            this.nouveauMotDePasse = nouveauMotDePasse;
        }
    }

    /** Réponse simple {"message": "..."} (succès ou erreur). */
    public static class Message {
        public String message;
    }

    // ---------- Profil ----------
    public static class ProfilResponse {
        public Long id;
        public String nom, prenom, email, telephone, photo, role, dateNaissance, allergies;
    }

    public static class ProfilUpdateRequest {
        public String nom, prenom, telephone, photo, dateNaissance, allergies;
    }

    public static class MotDePasseRequest {
        public String ancienMotDePasse, nouveauMotDePasse;
        public MotDePasseRequest(String ancien, String nouveau) {
            this.ancienMotDePasse = ancien;
            this.nouveauMotDePasse = nouveau;
        }
    }

    // ---------- Administrateur : comptes ----------
    public static class CompteResponse {
        public Long id;
        public String nom, prenom, email, telephone, role;
        public boolean actif;
    }

    public static class CompteRequest {
        public String nom, prenom, email, motDePasse, role;
        public CompteRequest(String nom, String prenom, String email, String motDePasse, String role) {
            this.nom = nom;
            this.prenom = prenom;
            this.email = email;
            this.motDePasse = motDePasse;
            this.role = role;
        }
    }

    public static class CompteModifRequest {
        public String nom, prenom, email;
        public CompteModifRequest(String nom, String prenom, String email) {
            this.nom = nom;
            this.prenom = prenom;
            this.email = email;
        }
    }

    public static class ActifRequest {
        public boolean actif;
        public ActifRequest(boolean actif) { this.actif = actif; }
    }

    // ---------- Administrateur : médecins ----------
    public static class MedecinResponse {
        public Long id, specialiteId, serviceId;
        public String nom, prenom, email, telephone, specialite, service;
        public int dureeConsultation;
        public boolean actif;
    }

    public static class MedecinRequest {
        public String nom, prenom, email, telephone, motDePasse;
        public Long specialiteId, serviceId;
        public Integer dureeConsultation;
    }

    // ---------- Administrateur : services et spécialités ----------
    public static class ReferentielResponse {
        public Long id;
        public String nom;
        public long nbMedecins;
    }

    public static class NomRequest {
        public String nom;
        public NomRequest(String nom) { this.nom = nom; }
    }

    // ---------- Sprint 2 : rendez-vous et file d'attente ----------
    /** Médecin qui a au moins un créneau libre le jour demandé. */
    public static class MedecinDisponible {
        public Long id, specialiteId;
        public String nom, prenom, specialite, service;
        public int dureeConsultation, creneauxLibres;
    }

    /** Un créneau de consultation : heures au format "21:00:00". */
    public static class Creneau {
        public Long id;
        public String heureDebut, heureFin, patient;
        public boolean libre;
    }

    public static class RendezVousRequest {
        public Long medecinId;
        public String date, heureDebut, motif;
        public RendezVousRequest(Long medecinId, String date, String heureDebut, String motif) {
            this.medecinId = medecinId;
            this.date = date;
            this.heureDebut = heureDebut;
            this.motif = motif;
        }
    }

    public static class RendezVous {
        public Long id, medecinId, patientId;
        public String medecin, specialite, patient, date, heureDebut, heureFin, motif, statut,
                ticketNumero, ticketStatut;
    }

    public static class MesRendezVous {
        public List<RendezVous> aVenir, passes;
    }

    // ----- Médecin : créneaux saisis par le médecin -----
    public static class CreneauSaisiRequest {
        public String date, heureDebut, heureFin;
        public CreneauSaisiRequest(String date, String heureDebut, String heureFin) {
            this.date = date;
            this.heureDebut = heureDebut;
            this.heureFin = heureFin;
        }
    }

    // ----- Administrateur : agenda d'un médecin -----
    public static class AgendaResponse {
        public Long medecinId;
        public String medecin, specialite, date;
        public int dureeConsultation;
        public List<Creneau> creneaux;
    }

    // ----- Dossier, consultation, prescription -----
    public static class LignePrescription {
        public String medicament, posologie, duree;
        public LignePrescription() {}
        public LignePrescription(String medicament, String posologie, String duree) {
            this.medicament = medicament;
            this.posologie = posologie;
            this.duree = duree;
        }
    }

    public static class HistoriqueItem {
        public Long consultationId;
        public String date, medecin, specialite, motif, diagnostic;
        public List<LignePrescription> prescription;
    }

    public static class DossierResponse {
        public Long patientId;
        public String nom, prenom, dateNaissance, telephone, allergies, motifRendezVous;
        public HistoriqueItem derniereConsultation;
        public List<HistoriqueItem> historique;
    }

    public static class ConsultationRequest {
        public String motif, examenClinique, diagnostic, notes;
        public ConsultationRequest(String motif, String examenClinique, String diagnostic, String notes) {
            this.motif = motif;
            this.examenClinique = examenClinique;
            this.diagnostic = diagnostic;
            this.notes = notes;
        }
    }

    public static class ConsultationResponse {
        public Long id, rendezVousId, patientId;
        public String patient, medecin, date, motif, examenClinique, diagnostic, notes, allergies;
    }

    public static class PrescriptionRequest {
        public List<LignePrescription> lignes;
        public PrescriptionRequest(List<LignePrescription> lignes) {
            this.lignes = lignes;
        }
    }

    public static class PrescriptionResponse {
        public Long id, consultationId;
        public String date, medecin, specialite, patient, diagnostic, allergies;
        public List<LignePrescription> lignes;
    }

    // ----- Factures -----
    public static class LigneFacture {
        public String libelle;
        public double montant;
    }

    public static class Facture {
        public Long id, consultationId;
        public String numero, dateEmission, statut, datePaiement, paiementPar, patient, medecin, specialite, diagnostic;
        public double total;
        public List<LigneFacture> lignes;
    }

    public static class MedecinService {
        public Long id;
        public String nom, specialite, service, statut, patientEnCours;
        public List<String> horaires;
        public int enAttente, termines, rendezVousTotal;
    }

    public static class TableauDeBord {
        public String date;
        public int patients, medecinsActifs, medecinsEnService, rdvTotal, rdvConfirmes, rdvTermines, rdvAnnules,
                facturesNombre, facturesPayees, facturesImpayees, fileEnAttente, fileEnConsultation;
        public double montantEncaisse, montantImpaye;
    }

    public static class Ticket {
        public Long id, rendezVousId, medecinId;
        public String numero, medecin, patient, date, heureDebut, statut;
        public int position, personnesDevant, attenteEstimeeMinutes;
    }
}
