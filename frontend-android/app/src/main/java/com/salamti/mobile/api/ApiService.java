package com.salamti.mobile.api;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {


    @POST("api/auth/login")
    Call<Modeles.AuthResponse> login(@Body Modeles.LoginRequest requete);

    @POST("api/auth/register")
    Call<Modeles.AuthResponse> register(@Body Modeles.RegisterRequest requete);

    @POST("api/auth/forgot-password")
    Call<Modeles.Message> motDePasseOublie(@Body Modeles.ForgotPasswordRequest requete);

    @POST("api/auth/reset-password")
    Call<Modeles.Message> reinitialiser(@Body Modeles.ResetPasswordRequest requete);


    @GET("api/profil")
    Call<Modeles.ProfilResponse> monProfil();

    @PUT("api/profil")
    Call<Modeles.ProfilResponse> modifierProfil(@Body Modeles.ProfilUpdateRequest requete);

    @PUT("api/profil/mot-de-passe")
    Call<Modeles.Message> changerMotDePasse(@Body Modeles.MotDePasseRequest requete);


    @GET("api/admin/comptes")
    Call<List<Modeles.CompteResponse>> comptes(@Query("q") String recherche,
                                               @Query("role") String role);

    @POST("api/admin/comptes")
    Call<Modeles.CompteResponse> creerCompte(@Body Modeles.CompteRequest requete);

    @PATCH("api/admin/comptes/{id}/actif")
    Call<Modeles.CompteResponse> changerActif(@Path("id") long id, @Body Modeles.ActifRequest requete);

    @PUT("api/admin/comptes/{id}")
    Call<Modeles.CompteResponse> modifierCompte(@Path("id") long id, @Body Modeles.CompteModifRequest requete);

    @DELETE("api/admin/comptes/{id}")
    Call<Modeles.Message> supprimerCompte(@Path("id") long id);


    @GET("api/admin/medecins")
    Call<List<Modeles.MedecinResponse>> medecins(@Query("q") String recherche,
                                                 @Query("specialiteId") Long specialiteId);

    @GET("api/admin/medecins/{id}")
    Call<Modeles.MedecinResponse> medecin(@Path("id") long id);

    @POST("api/admin/medecins")
    Call<Modeles.MedecinResponse> creerMedecin(@Body Modeles.MedecinRequest requete);

    @PUT("api/admin/medecins/{id}")
    Call<Modeles.MedecinResponse> modifierMedecin(@Path("id") long id, @Body Modeles.MedecinRequest requete);

    @DELETE("api/admin/medecins/{id}")
    Call<Modeles.Message> supprimerMedecin(@Path("id") long id);


    @GET("api/admin/services")
    Call<List<Modeles.ReferentielResponse>> services();

    @POST("api/admin/services")
    Call<Modeles.ReferentielResponse> creerService(@Body Modeles.NomRequest requete);

    @PUT("api/admin/services/{id}")
    Call<Modeles.ReferentielResponse> modifierService(@Path("id") long id, @Body Modeles.NomRequest requete);

    @DELETE("api/admin/services/{id}")
    Call<Void> supprimerService(@Path("id") long id);


    @GET("api/admin/specialites")
    Call<List<Modeles.ReferentielResponse>> specialites();

    @POST("api/admin/specialites")
    Call<Modeles.ReferentielResponse> creerSpecialite(@Body Modeles.NomRequest requete);

    @PUT("api/admin/specialites/{id}")
    Call<Modeles.ReferentielResponse> modifierSpecialite(@Path("id") long id, @Body Modeles.NomRequest requete);

    @DELETE("api/admin/specialites/{id}")
    Call<Void> supprimerSpecialite(@Path("id") long id);


    @GET("api/patient/specialites")
    Call<List<Modeles.ReferentielResponse>> specialitesPatient();

    @GET("api/patient/medecins-disponibles")
    Call<List<Modeles.MedecinDisponible>> medecinsDisponibles(@Query("specialiteId") Long specialiteId,
                                                              @Query("date") String date);

    @GET("api/patient/medecins/{id}/creneaux")
    Call<List<Modeles.Creneau>> creneauxMedecin(@Path("id") long id, @Query("date") String date);

    @POST("api/patient/rendez-vous")
    Call<Modeles.RendezVous> reserver(@Body Modeles.RendezVousRequest requete);

    @PUT("api/patient/rendez-vous/{id}/annuler")
    Call<Modeles.RendezVous> annulerRendezVous(@Path("id") long id);

    @GET("api/patient/rendez-vous")
    Call<Modeles.MesRendezVous> mesRendezVous();

    @GET("api/patient/file-attente")
    Call<List<Modeles.Ticket>> maFileAttente();


    @GET("api/medecin/creneaux")
    Call<List<Modeles.Creneau>> mesCreneaux(@Query("date") String date);

    @POST("api/medecin/creneaux")
    Call<List<Modeles.Creneau>> ajouterCreneau(@Body Modeles.CreneauSaisiRequest requete);

    @DELETE("api/medecin/creneaux/{id}")
    Call<List<Modeles.Creneau>> supprimerCreneau(@Path("id") long id);

    @GET("api/medecin/rendez-vous")
    Call<List<Modeles.RendezVous>> monPlanning(@Query("date") String date);

    @PUT("api/medecin/rendez-vous/{id}/demarrer")
    Call<Modeles.RendezVous> demarrer(@Path("id") Long id);

    @PUT("api/medecin/rendez-vous/{id}/terminer")
    Call<Modeles.RendezVous> terminer(@Path("id") Long id);


    @GET("api/admin/agenda/{medecinId}")
    Call<Modeles.AgendaResponse> agendaMedecin(@Path("medecinId") Long medecinId, @Query("date") String date);

    @GET("api/admin/file-attente")
    Call<List<Modeles.Ticket>> fileAdmin(@Query("statut") String statut, @Query("date") String date);


    @GET("api/medecin/patients/{patientId}/dossier")
    Call<Modeles.DossierResponse> dossier(@Path("patientId") Long patientId);

    @PUT("api/medecin/rendez-vous/{id}/consultation")
    Call<Modeles.ConsultationResponse> enregistrerConsultation(@Path("id") Long id,
                                                               @Body Modeles.ConsultationRequest requete);

    @GET("api/medecin/rendez-vous/{id}/consultation")
    Call<Modeles.ConsultationResponse> consultation(@Path("id") Long id);

    @PUT("api/medecin/rendez-vous/{id}/prescription")
    Call<Modeles.PrescriptionResponse> prescrire(@Path("id") Long id, @Body Modeles.PrescriptionRequest requete);

    @GET("api/medecin/rendez-vous/{id}/prescription")
    Call<Modeles.PrescriptionResponse> prescription(@Path("id") Long id);


    @GET("api/patient/prescriptions")
    Call<List<Modeles.PrescriptionResponse>> mesPrescriptions();


    @GET("api/patient/factures")
    Call<List<Modeles.Facture>> mesFactures();

    @GET("api/admin/factures")
    Call<List<Modeles.Facture>> facturesAdmin(@Query("statut") String statut, @Query("date") String date,
                                              @Query("q") String q);

    @PUT("api/admin/factures/{id}/paiement")
    Call<Modeles.Facture> payerFacture(@Path("id") Long id);

    @GET("api/admin/tableau-de-bord")
    Call<Modeles.TableauDeBord> tableauDeBord();

    @GET("api/admin/medecins-en-service")
    Call<List<Modeles.MedecinService>> medecinsEnService();

    @GET("api/admin/rendez-vous")
    Call<List<Modeles.RendezVous>> rendezVousAdmin(@Query("statut") String statut, @Query("date") String date);
}
