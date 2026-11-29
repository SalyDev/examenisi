# examenisi

API REST avec Spring Boot, PostgreSQL et JWT.

## Stack

- Java 21
- Spring Boot 4.0.10
- PostgreSQL 16
- jjwt 0.12.6
- springdoc-openapi 2.8.9

## Lancer le projet

### 1. Base de données

Se connecter à PostgreSQL et exécuter :

```sql
CREATE DATABASE tp_rest;
CREATE ROLE tp_api WITH LOGIN PASSWORD 'ton_mdp';
GRANT ALL PRIVILEGES ON DATABASE tp_rest TO tp_api;
\c tp_rest
GRANT ALL ON SCHEMA public TO tp_api;
```

### 2. Variables d'environnement

```bash
export DB_URL=jdbc:postgresql://localhost:5432/tp_rest
export DB_USERNAME=tp_api
export DB_PASSWORD=ton_mdp
export JWT_SECRET_BASE64=$(openssl rand -base64 32)
export JWT_TTL_SECONDS=900
export SPRING_PROFILES_ACTIVE=tp
```

La clé JWT se génère avec `openssl rand -base64 32`.
Ne jamais commiter ces valeurs.

### 3. Premier ADMIN

À faire une seule fois sur une base vierge :

```bash
export BOOTSTRAP_ADMIN_NAME="Admin"
export BOOTSTRAP_ADMIN_EMAIL="admin@example.com"
export BOOTSTRAP_ADMIN_PASSWORD="ton_mdp_admin"
export SPRING_PROFILES_ACTIVE=tp,bootstrap
./mvnw spring-boot:run
```

L'application s'arrête automatiquement après création du compte.
Ensuite relancer sans le profil bootstrap.

### 4. Démarrage normal

```bash
export SPRING_PROFILES_ACTIVE=tp
./mvnw spring-boot:run
```

### 5. Swagger

```
http://localhost:8080/swagger-ui/index.html
```

## Notes

**ddl-auto=update** : les données sont conservées entre les redémarrages, contrairement à `create` ou `create-drop`.

**CSRF désactivé** : l'API est stateless, le token passe par le header `Authorization`, pas par un cookie. CSRF ne s'applique pas ici.

**Révocation** : un token reste valide jusqu'à expiration (15 min) même après changement de mot de passe. Hors périmètre du TP.
