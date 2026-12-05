# Test automatique du Sprint 3, étape 3 (détail du tableau de bord : médecins en service et rendez-vous du jour)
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
if (-not ($rdv1.id -and $rdv2.id)) { Write-Host "Réservations impossibles." -ForegroundColor Red; exit 1 }
Write-Host ("Médecin : " + $emailMed + " / Medecin123!")
Write-Host ("Patients : " + $emailP1 + " et " + $emailP2 + " / Patient123!")

function EnService() { return Liste (Appel "GET" "/api/admin/medecins-en-service" $null $admin).Corps }
function Mien() { return @(EnService | Where-Object { $_.id -eq $medecinId })[0] }
$medecin2Id = $ids[$emailMed2]

Write-Host "`n=== A. Médecins en service ===" -ForegroundColor Cyan
$r = Appel "GET" "/api/admin/medecins-en-service" $null $admin
Verif "A1 La liste répond (200)" ($r.Code -eq 200) ("code " + $r.Code + " " + $r.Texte)
$liste = Liste $r.Corps
$m = Mien
Verif "A2 Le médecin avec des horaires est en service" ($m -ne $null) "absent de la liste"
Verif "A3 Le médecin sans horaires n'est pas en service" (@($liste | Where-Object { $_.id -eq $medecin2Id }).Count -eq 0) "présent alors qu'il n'a pas d'horaires"
Verif "A4 Au repos : DISPONIBLE, 2 en attente, 2 rendez-vous, horaires 06:00 - 23:00" ($m.statut -eq "DISPONIBLE" -and $m.enAttente -eq 2 -and $m.rendezVousTotal -eq 2 -and $m.termines -eq 0 -and (Liste $m.horaires)[0] -eq "06:00 - 23:00" -and $m.specialite -and $m.service) ($r.Texte)
$null = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/demarrer") $null $med
$m = Mien
Verif "A5 Consultation démarrée : EN_CONSULTATION avec le nom du patient, 1 en attente" ($m.statut -eq "EN_CONSULTATION" -and $m.patientEnCours -and $m.enAttente -eq 1) (($m | ConvertTo-Json -Compress))
$liste = EnService
Verif "A6 Le médecin en consultation passe en tête de liste" ($liste[0].statut -eq "EN_CONSULTATION") ("premier : " + $liste[0].nom + " " + $liste[0].statut)
$null = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/consultation") @{ motif = "Contrôle"; diagnostic = "Test suivi" } $med
$null = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/terminer") $null $med
$m = Mien
Verif "A7 Consultation terminée : de nouveau DISPONIBLE, 1 terminé, 1 en attente" ($m.statut -eq "DISPONIBLE" -and $m.termines -eq 1 -and $m.enAttente -eq 1 -and $m.rendezVousTotal -eq 2) (($m | ConvertTo-Json -Compress))

Write-Host "`n=== B. Rendez-vous du jour ===" -ForegroundColor Cyan
$r = Appel "GET" "/api/admin/rendez-vous" $null $admin
$tous = @((Liste $r.Corps) | Where-Object { $_.id -eq $rdv1.id -or $_.id -eq $rdv2.id })
Verif "B1 Les 2 rendez-vous de test apparaissent" ($r.Code -eq 200 -and $tous.Count -eq 2) ("code " + $r.Code + " " + $r.Texte)
$x1 = @($tous | Where-Object { $_.id -eq $rdv1.id })[0]
Verif "B2 Chaque ligne a patient, médecin, heure, statut et ticket" ($x1.patient -and $x1.medecin -and $x1.heureDebut -and $x1.statut -eq "TERMINE" -and $x1.ticketNumero -and $x1.ticketStatut -eq "TERMINE") (($x1 | ConvertTo-Json -Compress))
$r = Appel "GET" "/api/admin/rendez-vous?statut=TERMINE" $null $admin
$a = @((Liste $r.Corps) | Where-Object { $_.id -eq $rdv1.id }); $b = @((Liste $r.Corps) | Where-Object { $_.id -eq $rdv2.id })
Verif "B3 Filtre TERMINE : seulement le rendez-vous 1" ($r.Code -eq 200 -and $a.Count -eq 1 -and $b.Count -eq 0) ($r.Texte)
$r = Appel "GET" "/api/admin/rendez-vous?statut=CONFIRME" $null $admin
$a = @((Liste $r.Corps) | Where-Object { $_.id -eq $rdv1.id }); $b = @((Liste $r.Corps) | Where-Object { $_.id -eq $rdv2.id })
Verif "B4 Filtre CONFIRME : seulement le rendez-vous 2" ($r.Code -eq 200 -and $a.Count -eq 0 -and $b.Count -eq 1) ($r.Texte)
$null = Appel "PUT" ("/api/patient/rendez-vous/" + $rdv2.id + "/annuler") $null $p2
$r = Appel "GET" "/api/admin/rendez-vous?statut=ANNULE" $null $admin
$b = @((Liste $r.Corps) | Where-Object { $_.id -eq $rdv2.id })
Verif "B5 Filtre ANNULE : le rendez-vous annulé" ($r.Code -eq 200 -and $b.Count -eq 1 -and $b[0].statut -eq "ANNULE") ($r.Texte)
$r = Appel "GET" "/api/admin/rendez-vous?date=2000-01-01" $null $admin
Verif "B6 Un autre jour : aucun de nos rendez-vous" ($r.Code -eq 200 -and @((Liste $r.Corps) | Where-Object { $_.id -eq $rdv1.id }).Count -eq 0) ($r.Texte)
$r = Appel "GET" "/api/admin/rendez-vous?statut=BLABLA" $null $admin
Verif "B7 Filtre inconnu refusé (400)" ($r.Code -eq 400 -and $r.Corps.message) ("code " + $r.Code + " " + $r.Texte)
$m = Mien
Verif "B8 Le rendez-vous annulé ne compte plus pour le médecin (1 rendez-vous)" ($m.rendezVousTotal -eq 1 -and $m.enAttente -eq 0) (($m | ConvertTo-Json -Compress))

Write-Host "`n=== C. Sécurité ===" -ForegroundColor Cyan
foreach ($chemin in @("/api/admin/medecins-en-service", "/api/admin/rendez-vous")) {
    $r = Appel "GET" $chemin $null $p1
    Verif ("C1 Patient refusé : " + $chemin) ($r.Code -eq 401 -or $r.Code -eq 403) ("code " + $r.Code)
    $r = Appel "GET" $chemin $null $med
    Verif ("C2 Médecin refusé : " + $chemin) ($r.Code -eq 401 -or $r.Code -eq 403) ("code " + $r.Code)
    $r = Appel "GET" $chemin $null $null
    Verif ("C3 Sans connexion (401) : " + $chemin) ($r.Code -eq 401) ("code " + $r.Code)
}

Write-Host ("`nRésultat : " + $script:ok + " OK, " + $script:ko + " KO") -ForegroundColor Cyan
if ($script:ko -gt 0) { Write-Host "Copie-moi les lignes KO et je corrige." -ForegroundColor Yellow }
