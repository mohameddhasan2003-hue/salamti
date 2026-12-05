# Test automatique du Sprint 3, étape 2 (facturation)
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

Write-Host "`n=== A. Facture automatique à la fin de la consultation ===" -ForegroundColor Cyan
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/demarrer") $null $med
Verif "A0 Démarrer la consultation du patient 1" ($r.Code -eq 200) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/terminer") $null $med
Verif "A1 Terminer sans consultation enregistrée est refusé (400)" ($r.Code -eq 400 -and $r.Corps.message) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/patient/factures" $null $p1
Verif "A2 Aucune facture tant que la consultation n'est pas terminée" ($r.Code -eq 200 -and (Liste $r.Corps).Count -eq 0) ("code " + $r.Code + " " + $r.Texte)
$null = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/consultation") @{ motif = "Contrôle"; diagnostic = "Hypertension légère" } $med
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/terminer") $null $med
Verif "A3 Terminer après avoir saisi la consultation" ($r.Code -eq 200 -and $r.Corps.statut -eq "TERMINE") ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/patient/factures" $null $p1
$f1 = (Liste $r.Corps)[0]
Verif "A4 Le patient 1 a une facture NON_PAYEE de 40 DT (numéro F-xxxx, 1 ligne)" ($r.Code -eq 200 -and (Liste $r.Corps).Count -eq 1 -and $f1.statut -eq "NON_PAYEE" -and [decimal]$f1.total -eq 40 -and $f1.numero -like "F-*" -and (Liste $f1.lignes).Count -eq 1 -and $f1.datePaiement -eq $null) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/patient/factures" $null $p2
Verif "A5 L'autre patient ne voit aucune facture" ($r.Code -eq 200 -and (Liste $r.Corps).Count -eq 0) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" ("/api/patient/factures/" + $f1.id) $null $p1
Verif "A6 Détail de la facture (diagnostic, médecin, ligne)" ($r.Code -eq 200 -and $r.Corps.diagnostic -eq "Hypertension légère" -and $r.Corps.medecin -and $r.Corps.specialite) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" ("/api/patient/factures/" + $f1.id) $null $p2
Verif "A7 Un autre patient ne peut pas ouvrir cette facture (404)" ($r.Code -eq 404) ("code " + $r.Code + " " + $r.Texte)
$null = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv2.id + "/demarrer") $null $med
$null = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv2.id + "/consultation") @{ motif = "Douleur"; diagnostic = "Gastrite" } $med
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv2.id + "/terminer") $null $med
$r = Appel "GET" "/api/patient/factures" $null $p2
$f2 = (Liste $r.Corps)[0]
Verif "A8 Deuxième consultation : le patient 2 a sa facture, avec un numéro différent" ($r.Code -eq 200 -and (Liste $r.Corps).Count -eq 1 -and $f2.numero -ne $f1.numero) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/medecin/rendez-vous/" + $rdv1.id + "/terminer") $null $med
$r = Appel "GET" "/api/patient/factures" $null $p1
Verif "A9 Une seule facture par consultation (pas de doublon)" ((Liste $r.Corps).Count -eq 1) ("code " + $r.Code + " " + $r.Texte)

Write-Host "`n=== B. Administrateur : factures du jour ===" -ForegroundColor Cyan
$r = Appel "GET" "/api/admin/factures" $null $admin
$mes = @((Liste $r.Corps) | Where-Object { $_.id -eq $f1.id -or $_.id -eq $f2.id })
Verif "B1 Factures du jour : les 2 factures de test apparaissent" ($r.Code -eq 200 -and $mes.Count -eq 2) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/admin/factures?statut=NON_PAYEE" $null $admin
$mes = @((Liste $r.Corps) | Where-Object { $_.id -eq $f1.id -or $_.id -eq $f2.id })
Verif "B2 Filtre NON_PAYEE : les 2 factures" ($r.Code -eq 200 -and $mes.Count -eq 2) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/admin/factures?statut=PAYEE" $null $admin
$mes = @((Liste $r.Corps) | Where-Object { $_.id -eq $f1.id -or $_.id -eq $f2.id })
Verif "B3 Filtre PAYEE : aucune des 2 factures" ($r.Code -eq 200 -and $mes.Count -eq 0) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" ("/api/admin/factures?q=" + $f1.numero) $null $admin
$mes = @((Liste $r.Corps) | Where-Object { $_.id -eq $f1.id })
$autres = @((Liste $r.Corps) | Where-Object { $_.id -eq $f2.id })
Verif "B4 Recherche par numéro de facture" ($r.Code -eq 200 -and $mes.Count -eq 1 -and $autres.Count -eq 0) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" ("/api/admin/factures?q=" + $emailP2.Split('@')[0]) $null $admin
$mes = @((Liste $r.Corps) | Where-Object { $_.id -eq $f2.id })
Verif "B5 Recherche par nom du patient" ($r.Code -eq 200 -and $mes.Count -eq 1) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/admin/factures?date=2000-01-01" $null $admin
Verif "B6 Un autre jour : aucune de nos factures" ($r.Code -eq 200 -and @((Liste $r.Corps) | Where-Object { $_.id -eq $f1.id }).Count -eq 0) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/admin/factures?statut=BLABLA" $null $admin
Verif "B7 Filtre inconnu refusé (400)" ($r.Code -eq 400) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/admin/factures" $null $p1
Verif "B8 Un patient n'accède pas aux factures de l'administrateur" ($r.Code -eq 401 -or $r.Code -eq 403) ("code " + $r.Code)
$r = Appel "GET" "/api/admin/factures" $null $med
Verif "B9 Un médecin non plus" ($r.Code -eq 401 -or $r.Code -eq 403) ("code " + $r.Code)

Write-Host "`n=== C. Enregistrer un paiement ===" -ForegroundColor Cyan
$r = Appel "PUT" ("/api/admin/factures/" + $f1.id + "/paiement") $null $admin
Verif "C1 Paiement enregistré : PAYEE, date et administrateur renseignés" ($r.Code -eq 200 -and $r.Corps.statut -eq "PAYEE" -and $r.Corps.datePaiement -and $r.Corps.paiementPar) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/admin/factures/" + $f1.id + "/paiement") $null $admin
Verif "C2 Payer deux fois est refusé (400)" ($r.Code -eq 400 -and $r.Corps.message) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/admin/factures?statut=PAYEE" $null $admin
Verif "C3 Filtre PAYEE : seule la facture 1" ($r.Code -eq 200 -and @((Liste $r.Corps) | Where-Object { $_.id -eq $f1.id }).Count -eq 1 -and @((Liste $r.Corps) | Where-Object { $_.id -eq $f2.id }).Count -eq 0) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/admin/factures?statut=NON_PAYEE" $null $admin
Verif "C4 Filtre NON_PAYEE : seule la facture 2" ($r.Code -eq 200 -and @((Liste $r.Corps) | Where-Object { $_.id -eq $f2.id }).Count -eq 1 -and @((Liste $r.Corps) | Where-Object { $_.id -eq $f1.id }).Count -eq 0) ("code " + $r.Code + " " + $r.Texte)
$r = Appel "GET" "/api/patient/factures" $null $p1
Verif "C5 Le patient 1 voit sa facture PAYEE" ($r.Code -eq 200 -and (Liste $r.Corps)[0].statut -eq "PAYEE") ("code " + $r.Code + " " + $r.Texte)
$r = Appel "PUT" ("/api/admin/factures/" + $f2.id + "/paiement") $null $p2
Verif "C6 Un patient ne peut pas enregistrer un paiement" ($r.Code -eq 401 -or $r.Code -eq 403) ("code " + $r.Code)
$r = Appel "PUT" "/api/admin/factures/999999/paiement" $null $admin
Verif "C7 Facture introuvable (404)" ($r.Code -eq 404) ("code " + $r.Code + " " + $r.Texte)

Write-Host "`n=== D. Sécurité ===" -ForegroundColor Cyan
$r = Appel "GET" "/api/patient/factures" $null $null
Verif "D1 Sans connexion : accès refusé (401)" ($r.Code -eq 401) ("code " + $r.Code)

Write-Host ("`nRésultat : " + $script:ok + " OK, " + $script:ko + " KO") -ForegroundColor Cyan
if ($script:ko -gt 0) { Write-Host "Copie-moi les lignes KO et je corrige." -ForegroundColor Yellow }
