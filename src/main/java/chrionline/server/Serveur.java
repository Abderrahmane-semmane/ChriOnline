package chrionline.server;

import chrionline.db.DatabaseManager;
import chrionline.util.TransportTls;

import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;
import java.io.IOException;
import java.net.InetAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Serveur TCP ChriOnline — multi-clients (thread pool)
 *
 * Démarrage : java -cp ... chrionline.server.Serveur
 * Port       : 9090
 * Max clients: 10 simultanés
 */
public class Serveur {

    private static final int PORT        = 9090;
    private static final int MAX_CLIENTS = 10;

    public static void main(String[] args) {
        if (System.getProperty("javax.net.ssl.keyStore") == null) {
            System.err.println("[SERVEUR] Configurez le magasin de clés TLS avant le démarrage.");
            System.exit(1);
        }

        // 2. Pool de threads pour gérer plusieurs clients simultanément
        ExecutorService pool = Executors.newFixedThreadPool(MAX_CLIENTS);

        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║   SERVEUR CHRIONLINE  — TLS Port " + PORT + "   ║");
        System.out.println("║   Architecture : Client-Serveur Java     ║");
        System.out.println("║   Base de données locale                ║");
        System.out.println("║   Capacité : " + MAX_CLIENTS + " clients simultanés         ║");
        System.out.println("╚══════════════════════════════════════════╝");
        try (SSLServerSocket serverSocket = TransportTls.ecouter(InetAddress.getLoopbackAddress(), PORT)) {
            DatabaseManager.initialiserBase();
            System.out.println("[SERVEUR] TLS 1.3 en écoute sur " + serverSocket.getLocalSocketAddress());
            // Boucle principale : accepte les connexions indéfiniment
            while (true) {
                SSLSocket clientSocket = (SSLSocket) serverSocket.accept();
                System.out.println("[SERVEUR] Connexion acceptée depuis : "
                        + clientSocket.getInetAddress().getHostAddress());
                // Chaque client est géré dans son propre thread
                pool.execute(new ClientHandler(clientSocket));
            }
        } catch (IOException | IllegalStateException e) {
            System.err.println("[SERVEUR] Erreur fatale : " + e.getMessage());
        } finally {
            pool.shutdown();
            DatabaseManager.fermer();
        }
    }
}
