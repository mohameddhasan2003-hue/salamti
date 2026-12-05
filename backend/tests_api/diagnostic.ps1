# Diagnostic : compare le jeton de l'administrateur, du médecin et du patient de test.
$base = "http://localhost:8081"
function Essai($nom, $email, $mdp) {
    Write-Host "`n--- $nom ($email) ---" -ForegroundColor Cyan
    try {
        $l = Invoke-RestMethod -Method Post -Uri "$base/api/auth/login" -ContentType "application/json" -Body (@{ email = $email; motDePasse = $mdp } | ConvertTo-Json)
    } catch { Write-Host ("Connexion impossible : " + $_.Exception.Message) -ForegroundColor Red; return }
    Write-Host ("Connexion OK, role = " + $l.role + ", longueur du jeton = " + $l.token.Length)
    foreach ($chemin in @("/api/profil", "/api/patient/specialites", "/api/medecin/calendrier")) {
        try {
            $r = Invoke-WebRequest -UseBasicParsing -Uri "$base$chemin" -Headers @{ Authorization = "Bearer " + $l.token }
            Write-Host ("  " + $chemin + " -> " + [int]$r.StatusCode) -ForegroundColor Green
        } catch {
            $code = 0; if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode }
            Write-Host ("  " + $chemin + " -> " + $code) -ForegroundColor Yellow
        }
    }
}
Essai "Administrateur" "admin@salamti.tn" "Admin123!"
Essai "Patient de test" "patient1.1120204443@salamti.tn" "Patient123!"
Essai "Medecin de test" "dr.test1120204443@salamti.tn" "Medecin123!"
