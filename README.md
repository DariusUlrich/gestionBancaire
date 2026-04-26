# 🏦 ENNEDI-BANK — Backend Spring Boot

Backend REST complet, sécurisé et professionnel pour la plateforme bancaire **ENNEDI-BANK**.

---

## 🚀 Stack Technique

| Technologie | Version | Rôle |
|---|---|---|
| Java | 17+ | Langage principal |
| Spring Boot | 3.2.0 | Framework principal |
| Spring Security | 6.x | Authentification & autorisation |
| Spring Data JPA | 3.x | ORM / accès base de données |
| PostgreSQL | 14+ | Base de données (x2) |
| JWT (jjwt) | 0.12.3 | Tokens d'authentification |
| Lombok | 1.18.26 | Réduction du boilerplate |
| Springdoc OpenAPI | 2.3.0 | Documentation Swagger |
| iText PDF | 5.5.13.3 | Export PDF |
| Apache POI | 5.2.5 | Export Excel |
| Apache Commons CSV | 1.10 | Export CSV |
| Spring AOP | 3.x | Logging automatique |
| Spring Actuator | 3.x | Health checks |

---

## 📋 Prérequis

- **Java 17** ou supérieur
- **Maven 3.8+**
- **PostgreSQL 14+** (deux bases de données : `ennedibank` et `ennedibank_audit`)
- **Git**

---

## ⚙️ Installation & Démarrage

### 1. Cloner le projet

```bash
git clone https://github.com/DariusUlrich/gestionBancaire.git
cd ennedibank-bank-backend
```

### 2. Créer les bases de données PostgreSQL

```sql
-- Connexion à PostgreSQL
psql -U postgres

-- Créer les deux bases de données
CREATE DATABASE ennedibank;
CREATE DATABASE ennedibank_audit;

-- Créer un utilisateur dédié (recommandé en production)
CREATE USER ennedibank_user WITH ENCRYPTED PASSWORD 'your_secure_password';
GRANT ALL PRIVILEGES ON DATABASE ennedibank TO ennedibank_user;
GRANT ALL PRIVILEGES ON DATABASE ennedibank_audit TO ennedibank_user;
```

### 3. Configurer les variables d'environnement (optionnel)

L'application utilise des variables d'environnement avec des valeurs par défaut. Vous pouvez les configurer sans modifier le `application.yml` :

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ennedibank?currentSchema=core,public
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=your_password

export AUDIT_DB_URL=jdbc:postgresql://localhost:5432/ennedibank_audit
export AUDIT_DB_USERNAME=postgres
export AUDIT_DB_PASSWORD=your_password

export JWT_SECRET=your_256_bit_hex_secret_key_here
export PORT=8080
```

> 💡 Alternative : modifier directement `src/main/resources/application.yml`.

### 4. Installer les dépendances et démarrer

```bash
# Installer toutes les dépendances Maven
mvn clean install

# Démarrer l'application
mvn spring-boot:run

# OU build un JAR exécutable
mvn clean package -DskipTests
java -jar target/ennedi-bank.jar
```

L'application démarre sur : **http://localhost:8080**

> ⚠️ Hibernate est configuré avec `ddl-auto: none`. Vous devez exécuter les scripts SQL de la base de données avant le premier démarrage (voir dossier `database/`).

---

## 📚 Documentation API (Swagger)

Une fois l'application démarrée, accéder à :

| URL | Description |
|---|---|
| http://localhost:8080/swagger-ui.html | Interface Swagger UI |
| http://localhost:8080/api-docs | JSON OpenAPI |

**Pour tester les endpoints protégés dans Swagger :**
1. Appeler `POST /api/auth/login` avec vos identifiants
2. Copier le `token` retourné
3. Cliquer sur `Authorize` (bouton cadenas) en haut
4. Coller `Bearer {votre_token}`
5. Toutes les requêtes suivantes incluront le JWT automatiquement

---

## 🗂️ Architecture du Projet

```
src/main/java/com/ennedibank/
├── config/
│   ├── AsyncConfig.java            # Thread pools pour l'audit asynchrone
│   ├── AuditDatasourceConfig.java  # DataSource audit_db
│   ├── CoreDatasourceConfig.java   # DataSource core_db (primaire)
│   ├── CorsConfig.java             # CORS pour Angular (localhost:4200)
│   ├── JacksonConfig.java          # Sérialisation JSON
│   ├── SecurityConfig.java         # Spring Security + JWT
│   ├── SwaggerConfig.java          # Documentation OpenAPI
│   └── WebConfig.java              # Serveur fichiers statiques (avatars)
│
├── controller/
│   ├── AuthController.java         # POST /api/auth/login|register|logout|me
│   ├── UserController.java         # CRUD /api/users + profil + avatar
│   ├── AccountRequestController.java # /api/account-requests (demandes d'ouverture)
│   ├── AccountController.java      # CRUD /api/accounts + suspend|activate
│   ├── TransactionController.java  # /api/transactions + transfer + export
│   ├── NotificationController.java # /api/notifications
│   ├── ReportController.java       # /api/reports (statistiques dashboards)
│   └── AuditLogController.java     # /api/audit-logs (admin seulement)
│
├── dto/
│   ├── request/                    # Objets entrants (validation @Valid)
│   └── response/                   # Objets sortants (jamais d'entité directe)
│
├── entity/
│   ├── core/                       # Entités → core_db
│   │   ├── User.java
│   │   ├── Account.java
│   │   ├── AccountRequest.java     # Demandes d'ouverture de compte
│   │   ├── Transaction.java
│   │   └── Notification.java
│   └── audit/                      # Entités → audit_db
│       ├── AuditLog.java
│       ├── SecurityEvent.java
│       └── LoginAttempt.java
│
├── exception/
│   ├── GlobalExceptionHandler.java # Handler centralisé (@RestControllerAdvice)
│   ├── ResourceNotFoundException.java
│   ├── BadRequestException.java
│   ├── UnauthorizedException.java
│   └── ConflictException.java
│
├── interceptor/
│   └── LoggingAspect.java          # AOP : log automatique durée + erreurs
│
├── repository/
│   ├── core/                       # JPA Repositories → core_db
│   └── audit/                      # JPA Repositories → audit_db
│
├── security/
│   ├── JwtService.java             # Génération/validation tokens JWT
│   ├── JwtAuthenticationFilter.java # Filtre HTTP JWT
│   └── UserDetailsServiceImpl.java # Chargement utilisateur Spring Security
│
└── service/
    ├── AuditService.java           # Enregistrement audit (async)
    ├── AuthService.java            # Login, register, me
    ├── UserService.java            # CRUD utilisateurs + avatar
    ├── AccountRequestService.java  # Gestion des demandes de compte
    ├── AccountService.java         # CRUD comptes bancaires
    ├── TransactionService.java     # Virements + historique
    ├── NotificationService.java    # Notifications
    ├── ReportService.java          # Statistiques dashboards
    ├── ExportService.java          # Export CSV + PDF
    └── AuditLogService.java        # Lecture des logs audit
```

---

## 🌐 Endpoints API Complets

### 🔐 Authentification `/api/auth`

| Méthode | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/login` | ❌ | Connexion → JWT |
| POST | `/api/auth/register` | ❌ | Inscription |
| POST | `/api/auth/logout` | ✅ | Déconnexion |
| GET | `/api/auth/me` | ✅ | Profil connecté |

**Exemple login :**
```json
POST /api/auth/login
{
  "email": "admin@ennedi-bank.com",
  "password": "Admin1234!"
}
```

**Réponse :**
```json
{
  "success": true,
  "message": "Connexion réussie",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "type": "Bearer",
    "userId": 1,
    "email": "admin@ennedi-bank.com",
    "role": "ADMIN",
    "expiresIn": 86400000
  }
}
```

---

### 👤 Utilisateurs `/api/users`

| Méthode | Endpoint | Rôle | Description |
|---|---|---|---|
| GET | `/api/users` | ADMIN | Liste paginée |
| GET | `/api/users/{id}` | ADMIN | Par ID |
| POST | `/api/users` | ADMIN | Créer |
| PUT | `/api/users/{id}` | ADMIN | Modifier |
| PUT | `/api/users/{id}/block` | ADMIN | Bloquer |
| PUT | `/api/users/{id}/activate` | ADMIN | Activer |
| DELETE | `/api/users/{id}` | ADMIN | Soft delete |
| GET | `/api/users/profile` | USER | Mon profil |
| PUT | `/api/users/profile` | USER | Modifier profil |
| PUT | `/api/users/password` | USER | Changer MDP |
| POST | `/api/users/avatar` | USER | Upload avatar |

---

### 📝 Demandes de compte `/api/account-requests`

| Méthode | Endpoint | Rôle | Description |
|---|---|---|---|
| POST | `/api/account-requests` | USER | Créer une demande d'ouverture de compte |
| GET | `/api/account-requests/my` | USER | Mes demandes |
| GET | `/api/account-requests/pending` | ADMIN | Demandes en attente |
| GET | `/api/account-requests` | ADMIN | Toutes les demandes (filtre statut optionnel) |
| PUT | `/api/account-requests/{id}/approve` | ADMIN | Valider une demande |
| PUT | `/api/account-requests/{id}/reject` | ADMIN | Refuser une demande |

---

### 🏦 Comptes `/api/accounts`

| Méthode | Endpoint | Rôle | Description |
|---|---|---|---|
| GET | `/api/accounts` | ADMIN | Tous les comptes (paginé) |
| GET | `/api/accounts/my` | USER | Mes comptes |
| GET | `/api/accounts/{id}` | ANY | Par ID |
| GET | `/api/accounts/{id}/balance` | ANY | Solde |
| POST | `/api/accounts` | ADMIN | Créer compte |
| PUT | `/api/accounts/{id}/suspend` | ADMIN | Suspendre |
| PUT | `/api/accounts/{id}/activate` | ADMIN | Réactiver |
| DELETE | `/api/accounts/{id}` | ADMIN | Soft delete |

---

### 💸 Transactions `/api/transactions`

| Méthode | Endpoint | Rôle | Description |
|---|---|---|---|
| GET | `/api/transactions` | ADMIN | Toutes (filtres) |
| GET | `/api/transactions/recent` | ADMIN | 5 dernières |
| GET | `/api/transactions/my` | USER | Mes transactions |
| GET | `/api/transactions/my/recent` | USER | Mes 5 dernières |
| GET | `/api/transactions/{id}` | ANY | Par ID |
| POST | `/api/transactions/transfer` | USER | Effectuer virement |
| GET | `/api/transactions/export/csv` | ADMIN | Export CSV |
| GET | `/api/transactions/export/pdf` | ADMIN | Export PDF |

**Exemple virement :**
```json
POST /api/transactions/transfer
Authorization: Bearer {token}
{
  "fromAccountId": 1,
  "toAccountNumber": "EN12345678901234",
  "beneficiaryName": "Jean Dupont",
  "amount": 50000,
  "description": "Remboursement loyer"
}
```

---

### 🔔 Notifications `/api/notifications`

| Méthode | Endpoint | Description |
|---|---|---|
| GET | `/api/notifications` | Toutes (admin) |
| GET | `/api/notifications/my` | Les miennes |
| GET | `/api/notifications/count/unread` | Compteur non lus |
| PUT | `/api/notifications/{id}/read` | Marquer lu |
| PUT | `/api/notifications/read-all` | Tout marquer lu |
| DELETE | `/api/notifications/{id}` | Supprimer une |
| DELETE | `/api/notifications/all` | Tout supprimer |

---

### 📊 Rapports `/api/reports`

| Méthode | Endpoint | Rôle | Description |
|---|---|---|---|
| GET | `/api/reports/dashboard/stats` | ADMIN | Stats globales |
| GET | `/api/reports/monthly-revenue` | ADMIN | Revenus 12 mois |
| GET | `/api/reports/transactions/by-type` | ADMIN | Débit/Crédit |
| GET | `/api/reports/top-clients` | ADMIN | Top 5 clients |
| GET | `/api/reports/activity/12months` | ADMIN | Activité annuelle |
| GET | `/api/reports/client/stats` | USER | Stats client |

---

### 🔍 Audit `/api/audit-logs`

| Méthode | Endpoint | Description |
|---|---|---|
| GET | `/api/audit-logs` | Logs avec filtres (ADMIN) |

Paramètres : `?page=0&size=20&severity=HIGH&action=LOGIN&search=admin`

---

## 🔐 Architecture de Sécurité

### JWT
- Token valide **24 heures** (`jwt.expiration=86400000`)
- Refresh token valide **7 jours** (`jwt.refresh-expiration=604800000`)
- Algorithme : **HS256**
- Stockage côté client : `localStorage`

### Rôles
| Rôle | Accès |
|---|---|
| `SUPER_ADMIN` | Tout |
| `ADMIN` | Dashboard, users, accounts, transactions, reports, audit |
| `USER` | Ses comptes, ses transactions, son profil, demandes de compte |

### Protections actives
- ✅ BCrypt (force 12) pour les mots de passe
- ✅ CORS restreint à `localhost:4200` et domaines ENNEDI
- ✅ Soft delete (aucune suppression physique)
- ✅ Audit asynchrone de toutes les actions critiques
- ✅ Détection des tentatives de connexion échouées
- ✅ Logging des événements de sécurité suspects
- ✅ Validation `@Valid` sur tous les inputs
- ✅ Gestion globale des exceptions (pas de stack trace exposée)

---

## 🗄️ Architecture Double Base de Données

```
ennedibank (données métier)       ennedibank_audit (traçabilité)
├── core.users                    ├── audit_logs
├── core.accounts                 ├── login_attempts
├── core.account_requests         └── security_events
├── core.transactions
└── core.notifications
```

- **ennedibank (schema core)** : toutes les données fonctionnelles
- **ennedibank_audit** : traçabilité 100%, logs immuables, événements de sécurité
- Les deux bases sont gérées par deux `DataSource` Spring séparés

---

## 🔄 Format de Réponse API Standardisé

**Succès :**
```json
{
  "success": true,
  "message": "Description de l'opération",
  "data": { ... },
  "timestamp": "2024-01-15T14:30:00"
}
```

**Erreur :**
```json
{
  "success": false,
  "message": "Description de l'erreur",
  "data": null,
  "timestamp": "2024-01-15T14:30:00"
}
```

**Pagination :**
```json
{
  "success": true,
  "data": {
    "content": [ ... ],
    "totalElements": 150,
    "totalPages": 15,
    "currentPage": 0,
    "pageSize": 10,
    "first": true,
    "last": false
  }
}
```

---

## 🌍 Configuration Frontend Angular

Dans `src/environments/environment.ts` de votre projet Angular :

```typescript
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8080/api'
};
```

Le CORS est configuré pour accepter `http://localhost:4200` (Angular dev server).

---

## 📦 Commandes Utiles

```bash
# Démarrer en mode développement
mvn spring-boot:run

# Build production
mvn clean package -DskipTests
java -jar target/ennedi-bank.jar

# Tests unitaires
mvn test

# Vérifier les dépendances
mvn dependency:tree

# Mettre à jour les dépendances
mvn versions:display-dependency-updates
```

---

## 🚀 Déploiement Production

### Fichier JAR généré

Le build Maven produit `target/ennedi-bank.jar` (voir `<finalName>` dans le `pom.xml`).

### Variables d'environnement recommandées

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://prod-server:5432/ennedibank?currentSchema=core,public
export SPRING_DATASOURCE_USERNAME=ennedi_prod
export SPRING_DATASOURCE_PASSWORD=secret_password_prod
export AUDIT_DB_URL=jdbc:postgresql://prod-server:5432/ennedibank_audit
export AUDIT_DB_USERNAME=ennedi_prod
export AUDIT_DB_PASSWORD=secret_password_prod
export JWT_SECRET=your_256_bit_hex_secret_key_here
export JWT_EXPIRATION=86400000
export PORT=8080
```

### Docker (optionnel)

```dockerfile
FROM eclipse-temurin:17-jdk-alpine
WORKDIR /app
COPY target/ennedi-bank.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

---

## 🏥 Health Check (Actuator)

L'application expose un endpoint de santé :

| URL | Description |
|---|---|
| `GET /actuator/health` | Vérification de l'état de l'application (public) |

---

## 📝 Compte Admin par Défaut

> Créer manuellement le premier compte admin via la route `/api/auth/register`
> puis le promouvoir en ADMIN directement en base :

```sql
UPDATE core.users SET role = 'ADMIN' WHERE email = 'admin@ennedi-bank.com';
```

---

## 🤝 Compatibilité Frontend

Ce backend est conçu pour fonctionner avec le frontend **ENNEDI-BANK Angular 17+**.
Tous les endpoints correspondent exactement aux services Angular définis dans le projet frontend.

---

## 🧪 Tests & Qualité

Le projet inclut :
- Tests unitaires avec JUnit 5 et Mockito
- Tests de sécurité avec `spring-security-test`
- Logging AOP pour le traçage des performances

```bash
# Exécuter tous les tests
mvn test

# Exécuter un test spécifique
mvn test -Dtest=AuthServiceTest
```

---

*ENNEDI-BANK Backend — Développé avec Spring Boot 3 · Java 17 · PostgreSQL · Niveau Production*

