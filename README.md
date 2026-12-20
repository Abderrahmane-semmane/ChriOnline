# ChriOnline

ChriOnline est une boutique de démonstration en Java Swing. Elle permet de parcourir un catalogue, de préparer un panier et d’essayer un paiement fictif sur la machine locale.

Le simulateur chiffre les messages avec AES-GCM, protège la clé AES avec RSA-OAEP et signe la réponse avec RSA-PSS. L’option **Faux serveur** montre le refus d’une réponse signée avec une autre clé. Le client console du catalogue utilise un canal TLS 1.3 sur TCP, distinct de l’échange du formulaire de paiement.

## Démarrer dans Eclipse

1. Installer un JDK 21 ou supérieur.
2. Dans Eclipse, importer la racine du dépôt en tant que projet existant.
3. Exécuter `chrionline.App` comme application Java. La configuration **ChriOnline - Boutique** est également fournie.
4. Créer un compte de test, ajouter un article au panier, puis utiliser des données de carte fictives dans le formulaire de paiement.

L’application initialise le catalogue lors du premier démarrage. Elle enregistre les comptes, commandes et paiements de test dans le dossier local `data/`.

## Sources

- `src/main/java/chrionline/gui/` contient les écrans Swing et le suivi du paiement.
- `src/main/java/chrionline/service/SimulateurPaiementChiffre.java` contient l’échange de paiement local.
- `src/main/java/chrionline/util/TransportTls.java` contient la configuration du canal TLS du client et du serveur console.
