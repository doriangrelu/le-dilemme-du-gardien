# Gestion du déploiement

## Kubernetes

Disposer d'un Kube sur votre poste (minikube, K3s, etc...).
Effectuer un port forwarding sur le port 80 de votre poste pour accéder à votre cluster.

**Tips:** Si vous utilisez Docker Desktop et que vous utilisez kubeadm, le port forwarding est déjà géré.

## Keycloak

### Exporter configuration royaume

Connexion au PODD, puis exécution de la commande:

````shell
mkdir /opt/keycloak/data/export/
sh /opt/keycloak/bin/kc.sh export --dir /opt/keycloak/data/export/ --users different_files --users-per-file 100 --realm passport-demo
````