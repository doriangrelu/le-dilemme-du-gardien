# 🚀 Keycloak Deep Defense Demo

Ce projet propose une implémentation concrète pour sécuriser les communications entre une API Gateway et des
Micro-services tout en optimisant les performances. Il résout le dilemme entre l'introspection systématique (coûteuse en
I/O) et la confiance aveugle envers les headers HTTP.

## 🛠 Prérequis

Avant de commencer, assurez-vous d'avoir les outils suivants installés :

- JDK 25 (pour bénéficier des dernières optimisations Spring Boot 4)
- Maven (gestionnaire de dépendances)
- Kubernetes (Minikube, Kind ou un cluster distant)
- Bash (pour l'exécution des scripts d'automatisation)

## 📂 Structure du Projet

Le dépôt est organisé de la manière suivante :

- `deployment/` : Contient les manifestes Kubernetes pour l'infrastructure.
- `api-gateway/` : Implémentation de la Gateway avec Spring Cloud Gateway.
- `mon-service/` : Application Spring Boot 3 représentant notre micro-service final.
- Scripts à la racine :
    - `bootstrap.sh` : Initialise Keycloak dans Kubernetes et configure les Ingress.
    - `apply.sh` : Déploie les configurations spécifiques à Keycloak.
    - `delete.sh` : Nettoie l'environnement Kubernetes.

## 🏗 Architecture de la solution

L'idée centrale repose sur le concept de "Sceau d'Intégrité". Plutôt que de multiplier les appels vers Keycloak depuis
chaque micro-service, nous centralisons l'authentification à l'entrée et sécurisons le transport interne.

1. L'API Gateway reçoit le jeton utilisateur, réalise l'introspection.
2. Elle injecte les informations d'identité dans les Headers HTTP.
3. Elle génère un JWT Interne contenant un hash (SHA-256) de ces headers.
4. Le Micro-service valide ce JWT et l'intégrité des headers sans jamais re-solliciter Keycloak.

## 🚀 Installation et Démarrage

### 1. Initialisation de l'infrastructure (Kubernetes)

La première étape consiste à préparer votre cluster Kubernetes pour accueillir l'IAM (Keycloak).

````shell
# Rendre les scripts exécutables
chmod +x *.sh

# Lancer le bootstrap (Installation de Keycloak & Ingress)
./bootstrap.sh
````

Une fois le script terminé, Keycloak sera accessible via l'Ingress configuré. Vous pouvez vérifier l'état des pods
avec : `kubectl get pods -n keycloak`

Il vous faudra ensuite hoster le nom de domaine suivant : **keucloak-demo**.
Sans cela, il ne sera pas possible d'accéder à Keycloak et de passer la couche ingress.

### 2. 2. Déploiement des configurations (optionel)

Pour appliquer les manifests de configuration (Realms, Clients, Roles) en cas de modification, utilisez le script
dédié :

````shell
./apply.sh
````

## 🔐 Configuration de l'IAM (Keycloak)

L'infrastructure Keycloak déployée via les scripts de bootstrap repose sur une configuration stricte visant à minimiser
l'exposition des données dans le jeton initial.

**Le Realm : `passport-demo` :**

Toute la démonstration s'appuie sur un Realm dédié nommé passport-demo. Ce cloisonnement permet de simuler un
environnement de production isolé.

**Le Client Public : `insomnia-demo` :**

C'est le point d'entrée pour l'utilisateur final (simulé ici par un client comme Insomnia ou un navigateur).

- Flow : Authorization Code Flow (PKCE recommandé pour conformité OAuth2.1, mais non activé pour cette démo).
- Redirect URI : http://localhost (pour une récupération facile du code).
- Sécurité (Lightweight Token) : Ce client est configuré avec l'option "Full Scope Allowed" désactivée.
- Résultat : Le jeton JWT généré est extrêmement léger. Il ne contient que le strict minimum (sub, iss, exp). Les rôles
  et attributs utilisateurs sont volontairement absents du jeton porteur.

**Le Client Confidentiel : `api-gateway` :**

Ce client est utilisé exclusivement par notre composant Spring Cloud Gateway.

- **Type** : Confidentiel (nécessite un client_secret).
- **Rôle** : Il possède les droits nécessaires pour interroger l'endpoint d'introspection de Keycloak.
- **Fonctionnement** : Lorsque la Gateway reçoit le jeton de insomnia-demo, elle utilise ses propres identifiants pour
  demander à Keycloak : "Voici un jeton, donne-moi le profil complet de l'utilisateur".

## 🛰 Le composant API Gateway (`api-gateway`)

L'`API Gateway` joue le rôle de "Transtypeur de Confiance". Elle transforme un jeton opaque ou léger en un contexte
utilisateur riche et sécurisé pour le réseau interne.

**Fonctionnement standalone :**

Bien que destinée à tourner dans Kubernetes, l'API Gateway peut être lancée localement pour le développement :

````shell
cd api-gateway
mvn spring-boot:run
````

**Logique de transformation :**

1. **Interception** : Elle récupère le Bearer Token.
2. **Introspection** : Elle appelle Keycloak via le client confidentiel.
3. **Injection** : Elle extrait les rôles (ex: admin, user) et les injecte dans des headers personnalisés.
4. **Signature** (Le Sceau) : Elle calcule le hash de ces headers et génère un nouveau JWT interne, signé avec sa propre
   clé privée, qu'elle transmet au micro-service via le header **x-user-signature**.

## 🏗 Le Micro-service (`mon-service`)

Le composant `mon-service` est une application Spring Boot qui illustre la couche finale de la **Deep Defense**. Son
rôle est de traiter la requête métier, mais seulement après avoir validé que les informations d'identité transmises par
la Gateway sont authentiques.

**Mode de fonctionnement :**

Contrairement à une architecture classique, ce service ne fait aucun appel réseau vers Keycloak. Il n'a pas besoin de
connaître l'existence de l'IAM pour valider l'utilisateur.

Pour le lancer en standalone :

````shell
cd mon-service
mvn spring-boot:run
````

**La Mécanique de Validation (Zero Trust) :**

Le service implémente un filtre de sécurité (ou un Interceptor) qui effectue les étapes suivantes à chaque requête :

1. Extraction : Il récupère les headers métiers (ex: **x-user-authorities**) et le header de sécurité
   **x-user-signature**.
2. Vérification de Signature : Il valide la signature du JWT contenu dans **x-user-signature** en utilisant la clé
   publique de l'API Gateway.
3. Contrôle d'Intégrité (Le Hash) :
    - Le service extrait la claim du JWT.
    - Il recalcule localement le hash des headers reçus.
    - Si les deux valeurs correspondent, la requête est traitée. Sinon, elle est rejetée avec un code 403 Forbidden.

## 🧪 Matrice de Tests et Autorisations

Pour valider la granularité de la sécurité et la propagation des rôles via notre "Sceau d'Intégrité", l'environnement
est pré-configuré avec trois points d'accès et trois profils distincts.

**Les Endpoints exposés :**

La Gateway expose les routes suivantes (redirigeant vers mon-service) :

- GET http://localhost:8080/mon-service/a
- GET http://localhost:8080/mon-service/b
- GET http://localhost:8080/mon-service/c

**Utilisateurs et Rôles (Configuration Keycloak) :**

Trois utilisateurs ont été créés dans le royaume `passport-demo`. Chaque utilisateur possède un rôle spécifique lui
donnant accès à une seule ressource :

| Utilisateur (Login / Pass) | 	Rôle associé | 	Accès autorisé | 	Accès refusé |
|----------------------------|---------------|-----------------|---------------|
| aaaa / a	                  | UN_ROLE_A	    | Endpoint /a     | 	/b et /c     |
| bbbb / b	                  | UN_ROLE_B	    | Endpoint /b     | 	/a et /c     |
| cccc / c	                  | UN_ROLE_C	    | Endpoint /c     | 	/a et /b     |

## 🛠 Déroulement d'un test complet

Pour tester la solution, suivez ces étapes :

1. Authentification : Connectez-vous avec l'utilisateur *aaaa* via le client `insomnia-demo`. Vous récupérez un
   Lightweight
   Token (très court, sans rôles).
2. Appel Gateway : Envoyez la requête vers http://localhost:8080/mon-service/a.
3. Le travail de la Gateway :
    1. Elle introspecte le jeton auprès de Keycloak.
    2. Elle découvre que l'utilisateur a le rôle *UN_ROLE_A*.
    3. Elle injecte **x-user-authorities** / **x-user-id** / **x-user-signature**: _UN_ROLE_A_ et signe le Internal JWT
       contenant le hash de ce header.
4. Validation Micro-service :
    1. mon-service vérifie la signature du JWT interne et le hash du rôle.
    2. Il vérifie ensuite que le rôle **UN_ROLE_A** est bien présent pour autoriser l'accès à _l'endpoint /a_.
5. Test d'intrusion (échec) : Si l'utilisateur _aaaa_ tente d'accéder à _/b_, le micro-service recevra bien le rôle
   signé
   **UN_ROLE_A**, mais constatera que ce rôle n'est pas suffisant pour l'endpoint _/b_. Le système renvoie un **403
   Forbidden**.

**Pourquoi c'est une preuve de concept robuste ?**

Ce scénario démontre que :

- L'isolation est réelle : Bien que le jeton initial soit "vide" (lightweight), la Gateway a pu reconstituer le
  contexte.
- L'intégrité est garantie : Si vous essayez de modifier manuellement le header **x-user-authorities** pour mettre
  **UN_ROLE_B** lors
  d'un appel direct au micro-service, la validation du hash échouera, car le JWT interne ne contiendra pas la signature
  correspondant à cette modification.