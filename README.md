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
| MySQL | 8.0+ | Base de données (x2) |
| JWT (jjwt) | 0.12.3 | Tokens d'authentification |
| Lombok | latest | Réduction du boilerplate |
| Springdoc OpenAPI | 2.3.0 | Documentation Swagger |
| iText PDF | 5.5.13 | Export PDF |
| Apache Commons CSV | 1.10 | Export CSV |
| Spring AOP | 3.x | Logging automatique |

---

## 📋 Prérequis

- **Java 17** ou supérieur
- **Maven 3.8+**
- **MySQL 8.0+** (deux bases de données : `core_db` et `audit_db`)
- **Git**

---

## ⚙️ Installation & Démarrage

### 1. Cloner le projet

```bash
git clone https://github.com/ton-org/ennedi-bank-backend.git
cd ennedi-bank-backend
```

### 2. Créer les bases de données MySQL

```sql
-- Connexion à MySQL en tant que root
mysql -u root -p

-- Créer les deux bases de données
CREATE DATABASE IF NOT EXISTS core_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS audit_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- Créer un utilisateur dédié (recommandé en production)
CREATE USER 'ennedi_user'@'localhost' IDENTIFIED BY 'ennedi_password_secure';
GRANT ALL PRIVILEGES ON core_db.* TO 'ennedi_user'@'localhost';
GRANT ALL PRIVILEGES ON audit_db.* TO 'ennedi_user'@'localhost';
FLUSH PRIVILEGES;
```

### 3. Configurer les variables de connexion

Modifier `src/main/resources/application.yml` :

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/core_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
    username: root          # ← modifier
    password: root          # ← modifier

audit:
  datasource:
    url: jdbc:mysql://localhost:3306/audit_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
    username: root          # ← modifier
    password: root          # ← modifier
```

### 4. Installer les dépendances et démarrer

```bash
# Installer toutes les dépendances Maven
mvn clean install

# Démarrer l'application
mvn spring-boot:run

# OU build un JAR exécutable
mvn clean package -DskipTests
java -jar target/ennedi-bank-backend-1.0.0.jar
```

L'application démarre sur : **http://localhost:8080**

> 💡 Hibernate crée automatiquement les tables au premier démarrage (`ddl-auto: update`).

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

### 🏦 Comptes `/api/accounts`

| Méthode | Endpoint | Rôle | Description |
|---|---|---|---|
| GET | `/api/accounts` | ADMIN | Tous les comptes |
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
- Refresh token valide **7 jours**
- Algorithme : **HS256**
- Stockage côté client : `localStorage`

### Rôles
| Rôle | Accès |
|---|---|
| `SUPER_ADMIN` | Tout |
| `ADMIN` | Dashboard, users, accounts, transactions, reports, audit |
| `USER` | Ses comptes, ses transactions, son profil |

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
core_db (données métier)          audit_db (traçabilité)
├── users                         ├── audit_logs
├── accounts                      ├── login_attempts
├── transactions                  └── security_events
└── notifications
```

- **core_db** : toutes les données fonctionnelles
- **audit_db** : traçabilité 100%, logs immuables, événements de sécurité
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
java -jar target/ennedi-bank-backend-1.0.0.jar

# Tests unitaires
mvn test

# Vérifier les dépendances
mvn dependency:tree

# Mettre à jour les dépendances
mvn versions:display-dependency-updates
```

---

## 🚀 Déploiement Production

### Variables d'environnement recommandées

```bash
export DB_URL=jdbc:mysql://prod-server:3306/core_db
export DB_USER=ennedi_prod
export DB_PASSWORD=secret_password_prod
export AUDIT_DB_URL=jdbc:mysql://prod-server:3306/audit_db
export JWT_SECRET=your_256_bit_hex_secret_key_here
export JWT_EXPIRATION=86400000
```

### Docker (optionnel)

```dockerfile
FROM openjdk:17-jdk-slim
COPY target/ennedi-bank-backend-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

---

## 📝 Compte Admin par Défaut

> Créer manuellement le premier compte admin via la route `/api/auth/register`
> puis le promouvoir en ADMIN directement en base :

```sql
UPDATE core_db.users SET role = 'ADMIN' WHERE email = 'admin@ennedi-bank.com';
```

---

## 🤝 Compatibilité Frontend

Ce backend est conçu pour fonctionner avec le frontend **ENNEDI-BANK Angular 17+**.
Tous les endpoints correspondent exactement aux services Angular définis dans le projet frontend.

---

*ENNEDI-BANK Backend — Développé avec Spring Boot 3 · Java 17 · Niveau Production*
