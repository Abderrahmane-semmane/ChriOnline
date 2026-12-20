package chrionline.client;

import chrionline.util.TransportTls;

import javax.net.ssl.SSLSocket;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * Client TCP ChriOnline — Interface console
 *
 * Démarrage : java -cp ... chrionline.client.Client
 * Se connecte au serveur sur localhost:9090
 *
 * Commandes disponibles :
 *   INSCRIRE|nom|email|mdp|adresse
 *   CONNECTER|email|mdp
 *   LISTER_PRODUITS
 *   RECHERCHER|motCle|categorie|prixMin|prixMax
 *   AJOUTER_PANIER|token|idProduit|quantite
 *   VOIR_PANIER|token
 *   PASSER_COMMANDE|token
 *   PAYER|token|idCommande|CARTE_BANCAIRE
 *   HISTORIQUE|token
 *   DECONNECTER|token
 *   QUITTER
 */
public class Client {

    private static final String HOST = "localhost";
    private static final int    PORT = 9090;

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║     CLIENT CHRIONLINE — E-Commerce       ║");
        System.out.println("╚══════════════════════════════════════════╝");
        System.out.println("Connexion au serveur " + HOST + ":" + PORT + "...\n");

        try (SSLSocket socket       = TransportTls.connecter(HOST, PORT);
             BufferedReader in      = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter    out     = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
             Scanner        clavier = new Scanner(System.in)) {

            System.out.println("✓ Connecté au serveur ChriOnline — "
                    + socket.getSession().getProtocol() + " / "
                    + socket.getSession().getCipherSuite() + "\n");
            afficherAide();

            // Thread pour lire les réponses du serveur en temps réel
            Thread lecteur = new Thread(() -> {
                try {
                    String ligne;
                    while ((ligne = in.readLine()) != null) {
                        System.out.println("\n[SERVEUR] " + ligne);
                        System.out.print(">> ");
                    }
                } catch (IOException ignored) {}
            });
            lecteur.setDaemon(true);
            lecteur.start();

            // Boucle principale : saisie utilisateur → envoi au serveur
            System.out.print(">> ");
            while (clavier.hasNextLine()) {
                String saisie = clavier.nextLine().trim();
                if (saisie.isEmpty()) { System.out.print(">> "); continue; }
                out.println(saisie);
                if (saisie.equalsIgnoreCase("QUITTER")) break;
                Thread.sleep(300); // petite pause pour laisser la réponse arriver
                System.out.print(">> ");
            }

        } catch (IOException | IllegalStateException e) {
            System.err.println("\n[ERREUR] Connexion TLS impossible : " + e.getMessage());
            System.exit(1);
        } catch (InterruptedException ignored) {}

        System.out.println("\nAu revoir !");
    }

    private static void afficherAide() {
        System.out.println("── Commandes disponibles ─────────────────────────────────");
        System.out.println("  INSCRIRE|nom|email|mdp|adresse");
        System.out.println("  CONNECTER|email|mdp");
        System.out.println("  LISTER_PRODUITS");
        System.out.println("  RECHERCHER|motCle|categorie|prixMin|prixMax");
        System.out.println("  AJOUTER_PANIER|token|idProduit|quantite");
        System.out.println("  VOIR_PANIER|token");
        System.out.println("  PASSER_COMMANDE|token");
        System.out.println("  PAYER|token|idCommande|CARTE_BANCAIRE");
        System.out.println("  HISTORIQUE|token");
        System.out.println("  DECONNECTER|token");
        System.out.println("  QUITTER");
        System.out.println("──────────────────────────────────────────────────────────\n");
    }
}
