# Salamti : backend (Spring Boot)

API REST de l'application mobile Salamti. Cette première version contient :
- les 15 entités JPA qui correspondent à la base `salamti` ;
- l'authentification par jeton JWT avec les trois rôles (ADMINISTRATEUR, MEDECIN, PATIENT) ;
- la création de compte patient et la réinitialisation du mot de passe ;
- la création automatique du premier compte administrateur.

## Lancer le projet

1. Importer `Salamti_schema_mysql.sql` dans phpMyAdmin (base `salamti`).
2. Démarrer MySQL dans XAMPP.
3. Vérifier `src/main/resources/application.properties` (utilisateur et mot de passe MySQL).
4. Java 17 et Maven requis, puis : `mvn spring-boot:run` (ou lancer `SalamtiApplication` dans IntelliJ).
5. L'API écoute sur `http://localhost:8080`. Depuis l'émulateur Android, utiliser `http://10.0.2.2:8080`.

Au premier démarrage, un administrateur est créé : `admin@salamti.tn` / `Admin123!` (à changer dans `application.properties`).

## Routes

| Méthode | Route | Accès | Rôle |
|---|---|---|---|
| POST | `/api/auth/login` | public | Connexion, renvoie le jeton et le rôle |
| POST | `/api/auth/register` | public | Création d'un compte patient |
| POST | `/api/auth/forgot-password` | public | Demande de lien de réinitialisation |
| POST | `/api/auth/reset-password` | public | Nouveau mot de passe avec le jeton |
| GET | `/api/profil` | connecté | Profil de l'utilisateur connecté |
| `/api/admin/**` | à venir | ADMINISTRATEUR | Sprint 1 : comptes, médecins, services |
| `/api/medecin/**` | à venir | MEDECIN | Sprint 2 et 3 |
| `/api/patient/**` | à venir | PATIENT | Sprint 2 et 3 |

Le jeton s'envoie dans l'en-tête `Authorization: Bearer <jeton>`.

## Tester avec curl

```bash
# Connexion administrateur
curl -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" \
  -d '{"email":"admin@salamti.tn","motDePasse":"Admin123!"}'

# Profil avec le jeton reçu
curl http://localhost:8080/api/profil -H "Authorization: Bearer LE_JETON"

# Création d'un compte patient
curl -X POST http://localhost:8080/api/auth/register -H "Content-Type: application/json" \
  -d '{"nom":"Ben Ali","prenom":"Sami","email":"sami@mail.tn","motDePasse":"Motdepasse1","telephone":"+21600000000"}'
```

## Notes

- `spring.jpa.hibernate.ddl-auto=none` : les tables sont créées uniquement par le script SQL.
- Mot de passe oublié : le lien est affiché dans la console. L'envoi par email reste à brancher (JavaMailSender).
- Les erreurs sont renvoyées au format `{"message": "..."}`.
- Un compte désactivé ne peut plus se connecter, et son jeton cesse de fonctionner.
- Lombok est utilisé : activer le traitement des annotations dans l'IDE.
