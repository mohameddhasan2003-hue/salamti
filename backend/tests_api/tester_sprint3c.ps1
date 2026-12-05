# Test automatique du Sprint 3, étape 3 (tableau de bord de l'administrateur)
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
$avant = (Appel "GET" "/api/admin/tableau-de-bord" $null $admin).Corps
if ($avant -eq $null) { Write-Host "Tableau de bord indisponible (le backend est-il redémarré ?)" -ForegroundColor Red; exit 1 }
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
if (-not ($rdv1.id -and $rdv2.id)) { Write-Host "Réservations impossibles." -ForegroundColor Red; exit 1 }
Write-Host ("Médecin : " + $emailMed + " / Medecin123!")
Write-Host ("Patients : " + $emailP1 + " et " + $emailP2 + " / Patient123!")

function Tdb() { return (Appel "GET" "/api/admin/tableau-de-bord" $null $admin).Corps }
function Delta($champ, $apres) { return ([decimal]$apres.$champ - [decimal]$avant.$champ) }

Write-Host "`n=== A. Les chiffres du tableau de bord ===" -ForegroundColor Cyan
$r = Appel "GET" "/api/admin/tableau-de-bord" $null $admin
$t = $r.Corps
Verif "A1 Le tableau de bord répond avec la date du jour et tous les compteurs" ($r.Code -eq 200 -and $t.date -eq $aujourdhui -and $t.patients -ne $null -and $t.medecinsActifs -ne $null -and $t.medecinsEnService -ne $null -and $t.rdvTotal -ne $null -and $t.facturesNombre -ne $null -and $t.fileEnAttente -ne $null) ("code " + $r.Code + " " + $r.Texte)
Verif "A2 Patients : +2 (les 2 comptes de test)" ((Delta "patients" $t) -eq 2) ("avant " + $avant.patients + ", après " + $t.patients)
Verif "A3 Médecins actifs : +2" ((Delta "medecinsActifs" $t) -eq 2) ("avant " + $avant.medecinsActifs + ", après " + $t.medecinsActifs)
Verif "A4 Médecins en service aujourd'hui : +1 (seul le médecin avec des horaires)" ((Delta "medecinsEnService" $t) -eq 1) ("avant " + $avant.medecinsEnService + ", après " + $t.medecinsEnService)
Verif "A5 Rendez-vous du jour : +2 (tous confirmés)" ((Delta "rdvTotal" $t) -eq 2 -and (Delta "rdvConfirmes" $t) -eq 2) ($r.Texte)
Verif "A6 File en direct : +2 en attente, 0 en consultation" ((Delta "fileEnAttente" $t) -eq 2 -and (Delta "fileEnConsultation" $t) -eq 0) ($r.Texte)

Write-Host "`n=== B. Les chiffres bougent avec l'activité ===" -ForegroundColor Cyan
$null = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/demarrer") $null $med
$t = Tdb
Verif "B1 Consultation démarrée : 1 en consultation, 1 en attente" ((Delta "fileEnConsultation" $t) -eq 1 -and (Delta "fileEnAttente" $t) -eq 1) ("consultation " + $t.fileEnConsultation + ", attente " + $t.fileEnAttente)
$null = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/consultation") @{ motif = "Contrôle"; diagnostic = "Test tableau de bord" } $med
$null = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/terminer") $null $med
$t = Tdb
Verif "B2 Consultation terminée : 1 rendez-vous terminé, 1 confirmé" ((Delta "rdvTermines" $t) -eq 1 -and (Delta "rdvConfirmes" $t) -eq 1) ("terminés " + $t.rdvTermines + ", confirmés " + $t.rdvConfirmes)
Verif "B3 La facture automatique est comptée (1 facture impayée de 40 DT)" ((Delta "facturesNombre" $t) -eq 1 -and (Delta "facturesImpayees" $t) -eq 1 -and (Delta "montantImpaye" $t) -eq 40) ("factures " + $t.facturesNombre + ", impayé " + $t.montantImpaye)
Verif "B4 La file ne compte plus le patient terminé" ((Delta "fileEnConsultation" $t) -eq 0 -and (Delta "fileEnAttente" $t) -eq 1) ("consultation " + $t.fileEnConsultation + ", attente " + $t.fileEnAttente)
$f = (Liste (Appel "GET" "/api/patient/factures" $null $p1).Corps)[0]
$null = Appel "PUT" ("/api/admin/factures/" + $f.id + "/paiement") $null $admin
$t = Tdb
Verif "B5 Paiement enregistré : 1 facture payée, 40 DT encaissés, plus rien d'impayé" ((Delta "facturesPayees" $t) -eq 1 -and (Delta "montantEncaisse" $t) -eq 40 -and (Delta "facturesImpayees" $t) -eq 0 -and (Delta "montantImpaye" $t) -eq 0) ("payées " + $t.facturesPayees + ", encaissé " + $t.montantEncaisse)
$null = Appel "PUT" ("/api/patient/rendez-vous/" + $rdv2.id + "/annuler") $null $p2
$t = Tdb
Verif "B6 Rendez-vous annulé : 1 annulé, la file perd ce patient" ((Delta "rdvAnnules" $t) -eq 1 -and (Delta "rdvConfirmes" $t) -eq 0 -and (Delta "fileEnAttente" $t) -eq 0) ("annulés " + $t.rdvAnnules + ", attente " + $t.fileEnAttente)

Write-Host "`n=== C. Sécurité ===" -ForegroundColor Cyan
$r = Appel "GET" "/api/admin/tableau-de-bord" $null $p1
Verif "C1 Un patient n'accède pas au tableau de bord" ($r.Code -eq 401 -or $r.Code -eq 403) ("code " + $r.Code)
$r = Appel "GET" "/api/admin/tableau-de-bord" $null $med
Verif "C2 Un médecin non plus" ($r.Code -eq 401 -or $r.Code -eq 403) ("code " + $r.Code)
$r = Appel "GET" "/api/admin/tableau-de-bord" $null $null
Verif "C3 Sans connexion : accès refusé (401)" ($r.Code -eq 401) ("code " + $r.Code)

Write-Host ("`nRésultat : " + $script:ok + " OK, " + $script:ko + " KO") -ForegroundColor Cyan
if ($script:ko -gt 0) { Write-Host "Copie-moi les lignes KO et je corrige." -ForegroundColor Yellow }
