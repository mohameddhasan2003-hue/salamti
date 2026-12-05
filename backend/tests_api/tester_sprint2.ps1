# Test automatique du Sprint 2 (rendez-vous et file d'attente)
# Prérequis : MySQL et le backend (port 8081) sont démarrés.
# Le script crée ses propres comptes de test (médecin + 2 patients) avec un nom unique.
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
    try { $r = Invoke-WebRequest @req; $code = [int]$r.StatusCode; $texte = $r.Content }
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
$emailMed = "dr.test$suffixe@salamti.tn"
$r = Appel "POST" "/api/admin/medecins" @{ nom = "Test$suffixe"; prenom = "Docteur"; email = $emailMed; telephone = "+21620123456"; specialiteId = $spec.id; serviceId = $serv.id; dureeConsultation = 30; motDePasse = "Medecin123!" } $admin
if ($r.Code -ne 201) { Write-Host ("Création du médecin impossible : " + $r.Texte) -ForegroundColor Red; exit 1 }
$medecinId = $r.Corps.id
$emailP1 = "patient1.$suffixe@salamti.tn"; $emailP2 = "patient2.$suffixe@salamti.tn"
foreach ($e in @($emailP1, $emailP2)) {
    $r = Appel "POST" "/api/auth/register" @{ nom = "Patient"; prenom = $e.Split('@')[0]; email = $e; motDePasse = "Patient123!"; telephone = "+21620123456" } $null
    if ($r.Code -ge 300) { Write-Host ("Inscription impossible : " + $r.Texte) -ForegroundColor Red; exit 1 }
}
$med = Connexion $emailMed "Medecin123!"
$p1 = Connexion $emailP1 "Patient123!"
$p2 = Connexion $emailP2 "Patient123!"
Write-Host ("Médecin : " + $emailMed + " / Medecin123!")
Write-Host ("Patients : " + $emailP1 + " et " + $emailP2 + " / Patient123!")

Write-Host "`n=== A. Calendrier du médecin ===" -ForegroundColor Cyan
$jours = @("LUNDI","MARDI","MERCREDI","JEUDI","VENDREDI","SAMEDI","DIMANCHE")
$horaires = @(); foreach ($j in $jours) { $horaires += @{ jour = $j; heureDebut = "06:00"; heureFin = "23:00" } }
$r = Appel "PUT" "/api/medecin/calendrier" @{ dureeConsultation = 30; horaires = $horaires } $med
Verif "A1 Enregistrer les horaires (7 jours, 30 min)" ($r.Code -eq 200 -and (Liste $r.Corps.horaires).Count -eq 7) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" "/api/medecin/calendrier" @{ dureeConsultation = 30; horaires = @(@{ jour = "LUNDI"; heureDebut = "12:00"; heureFin = "09:00" }) } $med
Verif "A2 Refuser une heure de début après la fin" ($r.Code -eq 400) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" "/api/medecin/calendrier" @{ dureeConsultation = 30; horaires = @(@{ jour = "LUNDI"; heureDebut = "08:00"; heureFin = "12:00" }, @{ jour = "LUNDI"; heureDebut = "11:00"; heureFin = "15:00" }) } $med
Verif "A3 Refuser deux plages qui se chevauchent" ($r.Code -eq 400) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" "/api/medecin/calendrier" @{ dureeConsultation = 3; horaires = $horaires } $med
Verif "A4 Refuser une durée inférieure à 5 minutes" ($r.Code -eq 400) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/medecin/calendrier" $null $med
Verif "A5 Le calendrier valide est conservé après les refus" ($r.Code -eq 200 -and (Liste $r.Corps.horaires).Count -eq 7) ("code " + $r.Code + " " + $r.Texte)

Write-Host "`n=== B. Le patient cherche et réserve ===" -ForegroundColor Cyan
$r = Appel "GET" "/api/patient/specialites" $null $p1
Verif "B1 Liste des spécialités" ($r.Code -eq 200 -and (Liste $r.Corps).Count -ge 1) ("code " + $r.Code)
$r = Appel "GET" ("/api/patient/medecins-disponibles?specialiteId=" + $spec.id + "&date=" + $aujourdhui) $null $p1
$trouve = (Liste $r.Corps) | Where-Object { $_.id -eq $medecinId }
Verif "B2 Le médecin est proposé avec ses créneaux libres" ($r.Code -eq 200 -and $trouve -ne $null -and $trouve.creneauxLibres -ge 2) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" ("/api/patient/medecins/" + $medecinId + "/creneaux?date=" + $aujourdhui) $null $p1
$creneaux = Liste $r.Corps
Verif "B3 Liste des créneaux libres" ($r.Code -eq 200 -and $creneaux.Count -ge 2) ("code " + $r.Code + " " + $r.Texte)
if ($creneaux.Count -lt 2) { Write-Host "Pas assez de créneaux aujourd'hui (il est trop tard ?). Relance le test demain matin." -ForegroundColor Yellow; exit 1 }
$h1 = $creneaux[0].heureDebut; $h2 = $creneaux[1].heureDebut
$r = Appel "POST" "/api/patient/rendez-vous" @{ medecinId = $medecinId; date = $aujourdhui; heureDebut = $h1; motif = "Contrôle" } $p1
$rdv1 = $r.Corps
Verif "B4 Réservation confirmée automatiquement + ticket" ($r.Code -eq 201 -and $rdv1.statut -eq "CONFIRME" -and $rdv1.ticketNumero) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "POST" "/api/patient/rendez-vous" @{ medecinId = $medecinId; date = $aujourdhui; heureDebut = $h1 } $p2
Verif "B5 Le même créneau est refusé à un autre patient (409)" ($r.Code -eq 409) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" ("/api/patient/medecins/" + $medecinId + "/creneaux?date=" + $aujourdhui) $null $p2
Verif "B6 Le créneau réservé n'est plus proposé" (-not ((Liste $r.Corps) | Where-Object { $_.heureDebut -eq $h1 })) "le créneau est encore proposé"
$r = Appel "POST" "/api/patient/rendez-vous" @{ medecinId = $medecinId; date = $aujourdhui; heureDebut = $h2; motif = "Douleur" } $p2
$rdv2 = $r.Corps
Verif "B7 Deuxième patient : réservation sur un autre créneau" ($r.Code -eq 201 -and $rdv2.ticketNumero -ne $rdv1.ticketNumero) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "POST" "/api/patient/rendez-vous" @{ medecinId = $medecinId; date = "2020-01-01"; heureDebut = "09:00" } $p1
Verif "B8 Date passée refusée" ($r.Code -eq 400) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "POST" "/api/patient/rendez-vous" @{ medecinId = $medecinId; date = $aujourdhui; heureDebut = "07:07" } $p1
Verif "B9 Heure qui n'est pas un créneau refusée" ($r.Code -eq 400) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/patient/rendez-vous" $null $p1
Verif "B10 Mes rendez-vous : 1 à venir, 0 passé" ($r.Code -eq 200 -and (Liste $r.Corps.aVenir).Count -eq 1 -and (Liste $r.Corps.passes).Count -eq 0) ("code " + $r.Code + " " + $r.Texte)

Write-Host "`n=== C. File d'attente ===" -ForegroundColor Cyan
$r = Appel "GET" "/api/patient/file-attente" $null $p1
$t1 = (Liste $r.Corps)[0]
Verif "C1 Patient 1 : position 1, attente 0 minute" ($r.Code -eq 200 -and $t1.position -eq 1 -and $t1.attenteEstimeeMinutes -eq 0) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/patient/file-attente" $null $p2
$t2 = (Liste $r.Corps)[0]
Verif "C2 Patient 2 : position 2, 1 personne devant, attente 30 minutes" ($r.Code -eq 200 -and $t2.position -eq 2 -and $t2.personnesDevant -eq 1 -and $t2.attenteEstimeeMinutes -eq 30) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/admin/file-attente?statut=TOUT" $null $admin
$miens = (Liste $r.Corps) | Where-Object { $_.medecinId -eq $medecinId }
Verif "C3 Administrateur : file complète (2 tickets du médecin de test)" ($r.Code -eq 200 -and @($miens).Count -eq 2) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/admin/file-attente?statut=BLABLA" $null $admin
Verif "C4 Filtre inconnu refusé" ($r.Code -eq 400) ("code " + $r.Code)
$r = Appel "GET" ("/api/medecin/rendez-vous?date=" + $aujourdhui) $null $med
Verif "C5 Médecin : planning du jour avec 2 rendez-vous" ($r.Code -eq 200 -and (Liste $r.Corps).Count -eq 2) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" ("/api/medecin/creneaux?date=" + $aujourdhui) $null $med
$pris = (Liste $r.Corps) | Where-Object { $_.libre -eq $false }
Verif "C6 Médecin : 2 créneaux réservés avec le nom du patient" ($r.Code -eq 200 -and @($pris).Count -eq 2 -and $pris[0].patient) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" ("/api/admin/agenda/" + $medecinId + "?date=" + $aujourdhui) $null $admin
$prisA = (Liste $r.Corps.creneaux) | Where-Object { $_.libre -eq $false }
Verif "C7 Administrateur : agenda du médecin (2 créneaux réservés)" ($r.Code -eq 200 -and @($prisA).Count -eq 2) ("code " + $r.Code + " " + $r.Texte)

Write-Host "`n=== D. Déroulement d'une consultation ===" -ForegroundColor Cyan
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/demarrer") $null $med
Verif "D1 Le médecin appelle le patient 1 (ticket EN_COURS)" ($r.Code -eq 200 -and $r.Corps.ticketStatut -eq "EN_COURS") ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/admin/file-attente?statut=EN_COURS" $null $admin
Verif "D2 Administrateur : filtre EN_COURS" ($r.Code -eq 200 -and @((Liste $r.Corps) | Where-Object { $_.medecinId -eq $medecinId }).Count -eq 1) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/admin/file-attente?statut=EN_ATTENTE" $null $admin
Verif "D3 Administrateur : filtre EN_ATTENTE" ($r.Code -eq 200 -and @((Liste $r.Corps) | Where-Object { $_.medecinId -eq $medecinId }).Count -eq 1) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv2.id + "/demarrer") $null $med
Verif "D4 Impossible de démarrer un 2e patient en même temps (409)" ($r.Code -eq 409) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/patient/rendez-vous/" + $rdv1.id + "/annuler") $null $p1
Verif "D5 Annulation refusée quand la consultation est en cours" ($r.Code -eq 400) ("code " + $r.Code + " " + $r.Texte)
$null = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/consultation") @{ motif = "Contrôle"; diagnostic = "Test Sprint 2" } $med
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/terminer") $null $med
Verif "D6 Fin de la consultation (ticket et rendez-vous TERMINE)" ($r.Code -eq 200 -and $r.Corps.statut -eq "TERMINE" -and $r.Corps.ticketStatut -eq "TERMINE") ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/patient/file-attente" $null $p2
$t2 = (Liste $r.Corps)[0]
Verif "D7 Patient 2 avance : position 1, attente 0" ($r.Code -eq 200 -and $t2.position -eq 1 -and $t2.attenteEstimeeMinutes -eq 0) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/patient/file-attente" $null $p1
Verif "D8 Patient 1 n'est plus dans la file" ($r.Code -eq 200 -and (Liste $r.Corps).Count -eq 0) ("code " + $r.Code + " " + $r.Texte)

Write-Host "`n=== E. Annulation ===" -ForegroundColor Cyan
$r = Appel "PUT" ("/api/patient/rendez-vous/" + $rdv2.id + "/annuler") $null $p1
Verif "E1 Un patient ne peut pas annuler le rendez-vous d'un autre (404)" ($r.Code -eq 404) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/patient/rendez-vous/" + $rdv2.id + "/annuler") $null $p2
Verif "E2 Patient 2 annule : statut ANNULE, ticket ANNULE" ($r.Code -eq 200 -and $r.Corps.statut -eq "ANNULE" -and $r.Corps.ticketStatut -eq "ANNULE") ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" ("/api/patient/medecins/" + $medecinId + "/creneaux?date=" + $aujourdhui) $null $p1
Verif "E3 Le créneau annulé est de nouveau réservable" ((Liste $r.Corps) | Where-Object { $_.heureDebut -eq $h2 }) "le créneau n'est pas revenu"
$r = Appel "PUT" ("/api/patient/rendez-vous/" + $rdv2.id + "/annuler") $null $p2
Verif "E4 Annuler deux fois est refusé" ($r.Code -eq 400) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/patient/rendez-vous" $null $p2
Verif "E5 Le rendez-vous annulé est dans les passés" ($r.Code -eq 200 -and (Liste $r.Corps.aVenir).Count -eq 0 -and (Liste $r.Corps.passes).Count -eq 1) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "POST" "/api/patient/rendez-vous" @{ medecinId = $medecinId; date = $aujourdhui; heureDebut = $h2 } $p1
Verif "E6 Un autre patient peut réserver le créneau libéré" ($r.Code -eq 201) ("code " + $r.Code + " " + $r.Texte)

Write-Host "`n=== F. Sécurité ===" -ForegroundColor Cyan
$r = Appel "GET" "/api/medecin/calendrier" $null $p1
Verif "F1 Un patient n'accède pas à l'espace médecin (refusé)" ($r.Code -eq 401 -or $r.Code -eq 403) ("code " + $r.Code)
$r = Appel "GET" "/api/admin/file-attente" $null $med
Verif "F2 Un médecin n'accède pas à l'espace administrateur (refusé)" ($r.Code -eq 401 -or $r.Code -eq 403) ("code " + $r.Code)
$r = Appel "GET" "/api/patient/rendez-vous" $null $null
Verif "F3 Sans connexion : accès refusé (401)" ($r.Code -eq 401) ("code " + $r.Code)
$r = Appel "GET" "/api/patient/medecins-disponibles?date=pas-une-date" $null $p1
Verif "F4 Date mal écrite : message d'erreur clair (400)" ($r.Code -eq 400 -and $r.Corps.message) ("code " + $r.Code + " " + $r.Texte)

Write-Host ("`nRésultat : " + $script:ok + " OK, " + $script:ko + " KO") -ForegroundColor Cyan
if ($script:ko -gt 0) { Write-Host "Copie-moi les lignes KO et je corrige." -ForegroundColor Yellow }
