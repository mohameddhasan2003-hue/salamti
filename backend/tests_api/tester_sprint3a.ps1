# Test automatique du Sprint 3, étape 1 (dossier médical, consultation, prescription)
# Prérequis : MySQL et le backend (port 8081) sont démarrés.
# Le script crée ses propres comptes de test (2 médecins + 2 patients) avec un nom unique.
$base = "http://localhost:8081"
$suffixe = Get-Date -Format "MMddHHmmss"
$aujourdhui = Get-Date -Format "yyyy-MM-dd"
$script:ok = 0; $script:ko = 0

function Appel($methode, $chemin, $corps, $jeton) {
    $req = @{ Uri = "$base$chemin"; Method = $methode; UseBasicParsing = $true; Headers = @{} }
    if ($jeton) { $req.Headers["Authorization"] = "Bearer $jeton" }
    if ($corps -ne $null) {
        $req.ContentType = "application/json; charset=utf-8"
        $req.Body = [System.Text.Encoding]::UTF8.GetBytes(($corps | ConvertTo-Json -Depth 6))
    }
    $texte = ""; $code = 0
    try { $r = Invoke-WebRequest @req; $code = [int]$r.StatusCode; $texte = [System.Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray()) }
    catch {
        if ($_.Exception.Response -eq $null) { return @{ Code = 0; Corps = $null; Texte = $_.Exception.Message } }
        $code = [int]$_.Exception.Response.StatusCode
        if ($_.ErrorDetails -and $_.ErrorDetails.Message) { $texte = $_.ErrorDetails.Message }
        else { try { $texte = (New-Object IO.StreamReader($_.Exception.Response.GetResponseStream())).ReadToEnd() } catch { } }
    }
    $obj = $null
    if ($texte) { try { $obj = ConvertFrom-Json -InputObject $texte } catch { } }
    return @{ Code = $code; Corps = $obj; Texte = $texte }
}
function Liste($x) { if ($x -eq $null) { return ,@() } else { return ,@($x) } }
function Verif($nom, $condition, $detail) {
    if ($condition) { Write-Host ("  OK  " + $nom) -ForegroundColor Green; $script:ok++ }
    else { Write-Host ("  KO  " + $nom + "  -> " + $detail) -ForegroundColor Red; $script:ko++ }
}
function Connexion($email, $mdp) {
    $r = Appel "POST" "/api/auth/login" @{ email = $email; motDePasse = $mdp } $null
    if ($r.Code -ne 200) { Write-Host ("Connexion impossible pour " + $email + " : " + $r.Texte) -ForegroundColor Red; exit 1 }
    return $r.Corps.token
}

Write-Host "`n=== Préparation ===" -ForegroundColor Cyan
$admin = Connexion "admin@salamti.tn" "Admin123!"
$spec = (Liste (Appel "GET" "/api/admin/specialites" $null $admin).Corps)[0]
$serv = (Liste (Appel "GET" "/api/admin/services" $null $admin).Corps)[0]
$emailMed = "dr.test$suffixe@salamti.tn"; $emailMed2 = "dr.autre$suffixe@salamti.tn"
$ids = @{}
foreach ($e in @($emailMed, $emailMed2)) {
    $r = Appel "POST" "/api/admin/medecins" @{ nom = ("Test" + $suffixe); prenom = "Docteur"; email = $e; telephone = "+21620123456"; specialiteId = $spec.id; serviceId = $serv.id; dureeConsultation = 30; motDePasse = "Medecin123!" } $admin
    if ($r.Code -ne 201) { Write-Host ("Création du médecin impossible : " + $r.Texte) -ForegroundColor Red; exit 1 }
    $ids[$e] = $r.Corps.id
}
$medecinId = $ids[$emailMed]
$emailP1 = "patient1.$suffixe@salamti.tn"; $emailP2 = "patient2.$suffixe@salamti.tn"
foreach ($e in @($emailP1, $emailP2)) {
    $r = Appel "POST" "/api/auth/register" @{ nom = "Patient"; prenom = $e.Split('@')[0]; email = $e; motDePasse = "Patient123!"; telephone = "+21620123456" } $null
    if ($r.Code -ge 300) { Write-Host ("Inscription impossible : " + $r.Texte) -ForegroundColor Red; exit 1 }
}
$med = Connexion $emailMed "Medecin123!"
$med2 = Connexion $emailMed2 "Medecin123!"
$p1 = Connexion $emailP1 "Patient123!"
$p2 = Connexion $emailP2 "Patient123!"
$jours = @("LUNDI","MARDI","MERCREDI","JEUDI","VENDREDI","SAMEDI","DIMANCHE")
$horaires = @(); foreach ($j in $jours) { $horaires += @{ jour = $j; heureDebut = "06:00"; heureFin = "23:00" } }
$r = Appel "PUT" "/api/medecin/calendrier" @{ dureeConsultation = 30; horaires = $horaires } $med
if ($r.Code -ne 200) { Write-Host ("Calendrier impossible : " + $r.Texte) -ForegroundColor Red; exit 1 }
$r = Appel "GET" "/api/profil" $null $p1
$profil = $r.Corps
$r = Appel "PUT" "/api/profil" @{ nom = $profil.nom; prenom = $profil.prenom; telephone = $profil.telephone; allergies = "Pénicilline" } $p1
if ($r.Code -ne 200) { Write-Host ("Profil impossible : " + $r.Texte) -ForegroundColor Red; exit 1 }
$patient1Id = $profil.id
$r = Appel "GET" "/api/profil" $null $p2
$patient2Id = $r.Corps.id
$r = Appel "GET" ("/api/patient/medecins/" + $medecinId + "/creneaux?date=" + $aujourdhui) $null $p1
$cr = Liste $r.Corps
if ($cr.Count -lt 3) { Write-Host "Pas assez de créneaux aujourd'hui (il est trop tard ?). Relance le test demain matin." -ForegroundColor Yellow; exit 1 }
$rdv1 = (Appel "POST" "/api/patient/rendez-vous" @{ medecinId = $medecinId; date = $aujourdhui; heureDebut = $cr[0].heureDebut; motif = "Contrôle" } $p1).Corps
$rdv2 = (Appel "POST" "/api/patient/rendez-vous" @{ medecinId = $medecinId; date = $aujourdhui; heureDebut = $cr[1].heureDebut; motif = "Douleur" } $p2).Corps
$rdv3 = (Appel "POST" "/api/patient/rendez-vous" @{ medecinId = $medecinId; date = $aujourdhui; heureDebut = $cr[2].heureDebut; motif = "Allergie" } $p1).Corps
if (-not ($rdv1.id -and $rdv2.id -and $rdv3.id)) { Write-Host "Réservations impossibles." -ForegroundColor Red; exit 1 }
Write-Host ("Médecin : " + $emailMed + " / Medecin123!")
Write-Host ("Patients : " + $emailP1 + " et " + $emailP2 + " / Patient123!")

Write-Host "`n=== A. Dossier médical et accès ===" -ForegroundColor Cyan
$r = Appel "GET" ("/api/medecin/patients/" + $patient1Id + "/dossier") $null $med
Verif "A1 Le médecin ouvre le dossier (identité, allergie, motif du rendez-vous)" ($r.Code -eq 200 -and $r.Corps.allergies -eq "Pénicilline" -and $r.Corps.motifRendezVous -eq "Allergie" -and $r.Corps.derniereConsultation -eq $null) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" ("/api/medecin/patients/" + $patient1Id + "/dossier") $null $med2
Verif "A2 Un médecin qui ne suit pas ce patient est refusé (403)" ($r.Code -eq 403) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" ("/api/medecin/patients/" + $patient1Id + "/dossier") $null $p1
Verif "A3 Un patient n'accède pas au dossier (refusé)" ($r.Code -eq 401 -or $r.Code -eq 403) ("code " + $r.Code)
$r = Appel "GET" "/api/medecin/patients/999999/dossier" $null $med
Verif "A4 Patient introuvable (404)" ($r.Code -eq 404) ("code " + $r.Code + " " + $r.Texte)

Write-Host "`n=== B. Consultation et diagnostic ===" -ForegroundColor Cyan
$c1 = @{ motif = "Contrôle"; examenClinique = "Tension normale"; diagnostic = "Hypertension légère"; notes = "Revoir dans un mois" }
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/consultation") $c1 $med
Verif "B1 Consultation refusée tant que le rendez-vous n'est pas démarré (400)" ($r.Code -eq 400) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/demarrer") $null $med
Verif "B2 Démarrer la consultation" ($r.Code -eq 200 -and $r.Corps.ticketStatut -eq "EN_COURS") ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/consultation") @{ motif = "Contrôle"; examenClinique = "RAS"; diagnostic = "   " } $med
Verif "B3 Diagnostic obligatoire : sans diagnostic, refusé (400)" ($r.Code -eq 400 -and $r.Corps.message) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/consultation") $c1 $med
$consultId = $r.Corps.id
Verif "B4 Enregistrer la consultation (rappel de l'allergie)" ($r.Code -eq 200 -and $r.Corps.diagnostic -eq "Hypertension légère" -and $r.Corps.allergies -eq "Pénicilline") ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" ("/api/medecin/rendez-vous/" + $rdv1.id + "/consultation") $null $med
Verif "B5 Relire la consultation" ($r.Code -eq 200 -and $r.Corps.examenClinique -eq "Tension normale") ("code " + $r.Code + " " + $r.Texte)
$c1.diagnostic = "Hypertension modérée"
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/consultation") $c1 $med
Verif "B6 Modifier le diagnostic ne crée pas de doublon" ($r.Code -eq 200 -and $r.Corps.id -eq $consultId -and $r.Corps.diagnostic -eq "Hypertension modérée") ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/consultation") $c1 $med2
Verif "B7 Un autre médecin ne peut pas saisir cette consultation (403)" ($r.Code -eq 403) ("code " + $r.Code + " " + $r.Texte)

Write-Host "`n=== C. Prescription ===" -ForegroundColor Cyan
$ligne1 = @{ medicament = "Amlodipine 5 mg"; posologie = "1 comprimé le matin"; duree = "30 jours" }
$ligne2 = @{ medicament = "Paracétamol 1 g"; posologie = "3 fois par jour"; duree = "5 jours" }
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv2.id + "/prescription") @{ lignes = @($ligne1) } $med
Verif "C1 Prescription refusée sans consultation enregistrée (400)" ($r.Code -eq 400) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/prescription") @{ lignes = @() } $med
Verif "C2 Prescription vide refusée (400)" ($r.Code -eq 400 -and $r.Corps.message) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/prescription") @{ lignes = @(@{ medicament = "Aspirine"; posologie = ""; duree = "3 jours" }) } $med
Verif "C3 Ligne incomplète refusée (400)" ($r.Code -eq 400) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/prescription") @{ lignes = @($ligne1, $ligne2) } $med
Verif "C4 Envoyer la prescription (2 médicaments, rappel de l'allergie)" ($r.Code -eq 200 -and (Liste $r.Corps.lignes).Count -eq 2 -and $r.Corps.allergies -eq "Pénicilline") ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/prescription") @{ lignes = @($ligne1) } $med
Verif "C5 Modifier la prescription la remplace (1 médicament)" ($r.Code -eq 200 -and (Liste $r.Corps.lignes).Count -eq 1) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" ("/api/medecin/rendez-vous/" + $rdv1.id + "/prescription") $null $med
Verif "C6 Relire la prescription" ($r.Code -eq 200 -and $r.Corps.lignes[0].medicament -eq "Amlodipine 5 mg") ("code " + $r.Code + " " + $r.Texte)

Write-Host "`n=== D. Le patient et l'historique ===" -ForegroundColor Cyan
$r = Appel "GET" "/api/patient/prescriptions" $null $p1
Verif "D1 Le patient voit sa prescription" ($r.Code -eq 200 -and (Liste $r.Corps).Count -eq 1 -and $r.Corps[0].diagnostic -eq "Hypertension modérée") ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/patient/prescriptions" $null $p2
Verif "D2 L'autre patient ne voit rien" ($r.Code -eq 200 -and (Liste $r.Corps).Count -eq 0) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/patient/prescriptions" $null $med
Verif "D3 Un médecin n'accède pas aux prescriptions du patient (refusé)" ($r.Code -eq 401 -or $r.Code -eq 403) ("code " + $r.Code)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/terminer") $null $med
Verif "D4 Terminer la première consultation" ($r.Code -eq 200 -and $r.Corps.statut -eq "TERMINE") ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv3.id + "/demarrer") $null $med
Verif "D5 Démarrer la deuxième consultation du même patient" ($r.Code -eq 200) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv3.id + "/consultation") @{ motif = "Allergie"; diagnostic = "Rhinite allergique" } $med
Verif "D6 Enregistrer la deuxième consultation (motif repris du rendez-vous)" ($r.Code -eq 200 -and $r.Corps.motif -eq "Allergie") ("code " + $r.Code + " " + $r.Texte)
Start-Sleep -Seconds 1
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv3.id + "/terminer") $null $med
$r = Appel "GET" ("/api/medecin/patients/" + $patient1Id + "/dossier") $null $med
$h = Liste $r.Corps.historique
Verif "D7 Historique : 2 consultations, la plus récente en premier" ($r.Code -eq 200 -and $h.Count -eq 2 -and $h[0].diagnostic -eq "Rhinite allergique" -and $h[1].diagnostic -eq "Hypertension modérée") ("code " + $r.Code + " " + $r.Texte)
Verif "D8 L'historique rappelle la prescription associée" ($h.Count -eq 2 -and (Liste $h[1].prescription).Count -eq 1 -and $r.Corps.derniereConsultation.diagnostic -eq "Rhinite allergique") ($r.Texte)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/consultation") @{ motif = "Contrôle"; diagnostic = "Hypertension modérée (corrigé)" } $med
Verif "D9 Après la fin, la consultation peut encore être corrigée" ($r.Code -eq 200) ("code " + $r.Code + " " + $r.Texte)

Write-Host "`n=== E. Sécurité ===" -ForegroundColor Cyan
$r = Appel "GET" "/api/patient/prescriptions" $null $null
Verif "E1 Sans connexion : accès refusé (401)" ($r.Code -eq 401) ("code " + $r.Code)

Write-Host ("`nRésultat : " + $script:ok + " OK, " + $script:ko + " KO") -ForegroundColor Cyan
if ($script:ko -gt 0) { Write-Host "Copie-moi les lignes KO et je corrige." -ForegroundColor Yellow }
