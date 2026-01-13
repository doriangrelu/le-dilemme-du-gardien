# Le Dilemme du Gardien

## Introduction

Imaginez une métropole numérique où chaque micro-service est un bâtiment hautement sécurisé. Dans une architecture
moderne, Keycloak 26 agit comme le centre d’état civil, délivrant des laissez-passer. Pour fluidifier le trafic, nous
utilisons désormais des Lightweight Access Tokens : des jetons d'identité minimalistes, rapides à transporter, mais qui
ne révèlent presque rien sur le porteur au premier coup d'œil.

Dans ce ballet de requêtes, **l'API Gateway se tient à la frontière**, filtrant les entrées. Mais une fois la porte
franchie, le chaos guette. Si chaque **bâtiment (micro-service)** doit appeler **le centre d'état civil** pour vérifier
les
droits d'un visiteur, la ville sature sous le poids des communications. À l'inverse, si les gardiens se contentent de
*simples étiquettes* épinglées sur les dossiers pour se faire confiance, la sécurité s'effondre : n'importe quel
imposteur
infiltré pourrait falsifier ses propres droits.

C'est ici que se joue le futur de nos architectures : comment garantir une Défense en Profondeur impénétrable sans
transformer notre système en une usine à gaz paralysée par les appels réseau ? Entre la rapidité des headers et la
rigueur de la cryptographie, il existe une troisième voie.

![Dilemme du gardien](doc/dilemme_du_gardien.png "Le Dilemme du Gardien")


----

## L'Architecture en place

Pour bien comprendre la solution que nous allons explorer, arrêtons-nous sur les forces en présence. Notre écosystème
s'appuie sur une API Gateway robuste qui sert de rempart, tandis que nos micro-services communiquent dans un réseau
interne souvent jugé sûr par défaut.

En mode nominal, lorsqu'un utilisateur sollicite une ressource, son jeton léger est intercepté par la Gateway. Celle-ci
effectue l'indispensable travail d'introspection auprès de Keycloak pour donner un sens à ce jeton. Tout semble fluide,
jusqu'à ce que l'on observe de plus près ce qu'il se passe "sous le capot" de nos échanges internes...

## La problématique : L'asphyxie par les I/O

C'est ici que le piège se referme. En voulant rester "stateless" et sécurisé, on tombe souvent dans le travers de la
multiplication des I/O. Si votre application est composée d'une dizaine de services qui s'appellent en cascade, chaque
requête utilisateur déclenche une tempête d'appels vers Keycloak.

Chaque micro-service, soucieux de sa propre sécurité, redemande : "Qui est cet utilisateur et quels sont ses rôles ?".
Cette redondance crée une latence insupportable et transforme votre IAM en un point de congestion critique. Pour sauver
les performances, beaucoup font alors un choix dangereux...

![Schéma deep defence introspection pour chaque micro service](doc/deep_defence_introspect.png "Deep defence + I/O")

## Le mirage des headers simples et l'abandon de la Deep Defense

La tentation est grande : **laisser la Gateway faire l'introspection** une fois pour toutes, puis "taguer" la requête
avec
des headers HTTP classiques (*X-User-Roles*). Le micro-service n'a plus qu'à lire ces textes bruts. C'est simple, c'est
rapide, mais c'est une rupture totale de la chaîne de confiance.

Dans une stratégie de **Deep Defense**, on ne fait jamais confiance au réseau (*zero trust*). Si un attaquant parvient à
compromettre un
seul conteneur interne, il peut forger ces headers et naviguer de service en service avec les droits d'un
administrateur. Nous avons gagné en vitesse, mais nous avons ouvert la boîte de Pandore.

![Schéma deep defence introspection pour API Gateway, et validation légère pour les micro services](doc/deep_defence_headers.png "Deep defence + Validation")

## La Solution : Le Sceau d'Intégrité Interne (Internal JWT)

C'est précisément pour réconcilier ces deux mondes — la performance des headers et la certitude de la cryptographie —
que j'ai conçu cette approche : le JWT de hachage.

L'idée est d'ajouter une couche de vérification mathématique légère, mais difficilement violable. La Gateway, après
avoir
introspecté
le jeton Keycloak, génère les headers nécessaires, mais elle les accompagne d'un **Internal JWT**. Ce jeton interne ne
contient pas forcément toutes les données, mais il contient un hash (une empreinte numérique) des headers envoyés.
Ce JWT doit avoir une courte durée de vie de l'ordre de la minute, et ne jamais être divulgué sur des frontchannels.

Désormais, le micro-service ne se contente plus de lire les headers ; il vérifie, grâce à la signature de la Gateway,
que ces headers n'ont pas été altérés en chemin. On obtient ainsi une validation "Zero Trust" locale, ultra-performante,
sans jamais avoir besoin de rappeler Keycloak. Tout cela grâce à la présence du JWT qui est difficile à forger.

----

## Sous le capot : À quoi ressemble le Sceau d'Intégrité ?

Concrètement, la Gateway ne se contente pas de transmettre des informations ; elle émet un certificat d'authenticité
éphémère. Voici à quoi ressemble le payload de l'Internal JWT généré par la Gateway :

````json
{
  "iss": "http://monnomdedomaine.fr",
  "exp": 1735680060,
  "sub": "5fbb2a7e4b2d4..."
}
````

### Le flux logique pour le développeur :

La Gateway concatène les valeurs des headers (ex: roles=admin;user=jdou).

1. Elle calcule le Hash de cette chaîne.
2. Elle signe le JWT interne avec sa clé privée.
3. Le Micro-service reçoit la requête, recalcule le hash des headers reçus et le compare avec le claim sub du JWT après
   avoir vérifié la signature avec la clé publique de la Gateway.

### Pourquoi c'est une victoire pour vos équipes ?

- **Pour les Ops** : Keycloak respire. La charge d'introspection est divisée par le nombre de micro-services dans la
  chaîne d'appel.
- **Pour les SecOps** : Le principe de Deep Defense est respecté. Même une intrusion dans le réseau interne ne permet
  pas d'usurper une identité sans la clé de signature de la Gateway.
- **Pour les Développeurs** : La validation est centralisée dans un middleware léger, sans complexité d'appels
  asynchrones vers l'IAM.

----

## Conclusion : Sécuriser sans ralentir

Le passage à Keycloak 26 et aux jetons légers est une opportunité de repenser notre manière de propager l'identité. En
combinant l'efficacité des headers et la rigueur d'un JWT de signature interne, nous prouvons que la sécurité n'est pas
forcément l'ennemie de la performance. C'est le socle d'une architecture résiliente et véritablement Zero Trust.

----

## Accès démonstration

Vous pouvez accèder et tester cette solution via la [démonstration](DEMO.md).

----

## Remerciements

Je tiens à remercier chaleureusement **Max CABOURG**, qui m'a invité à réfléchir en profondeur sur ce défi spécifique de
performance lié à la Deep Defense. Nos échanges sur l'équilibre entre la rigueur cryptographique et l'efficacité
opérationnelle ont été l'étincelle qui a mené à la conception de cette solution de "Sceau d'Intégrité Interne".

## Auteur

**Dorian GRELU**

[Linkedin](https://www.linkedin.com/in/dorian-grelu/?originalSubdomain=fr)

![Photo profil Linkedin Dorian GRELU](doc/profil.jpg)
