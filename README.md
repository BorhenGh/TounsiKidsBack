# TounsiKids — Back-end

TounsiKids est une boutique en ligne de jouets pour enfants. Ce dépôt contient l'API REST :
inscription et connexion des utilisateurs, catalogue de produits et profil utilisateur.

- Spring Boot 3.1 / Java 17
- Spring Security avec JWT (jeton d'accès + jeton de rafraîchissement)
- Spring Data JPA, MySQL

## Lancer le projet

Prérequis : Java 17 et un serveur MySQL local (la base `tounsikids` est créée au premier lancement).

Variables d'environnement :

| Variable | Rôle | Valeur par défaut (développement) |
|---|---|---|
| `DB_USERNAME` | utilisateur MySQL | `root` |
| `DB_PASSWORD` | mot de passe MySQL | vide |
| `JWT_SECRET_KEY` | clé de signature des JWT (à définir hors développement) | clé d'exemple publique |
| `UPLOAD_PATH` | dossier des images de profil envoyées | `./uploads` |

```bash
export DB_USERNAME=root
export DB_PASSWORD=motdepasse
export JWT_SECRET_KEY=une_cle_hexadecimale_de_64_caracteres
export UPLOAD_PATH=./uploads
./mvnw spring-boot:run
```

L'API écoute sur `http://localhost:8080` (routes sous `/api/v1/`).

## Front-end et démo

- Front-end : [BorhenGh/TounsiKidsFront](https://github.com/BorhenGh/TounsiKidsFront)
- Démo en ligne : https://portoflioborhen.vercel.app/demos/tounsikids/
