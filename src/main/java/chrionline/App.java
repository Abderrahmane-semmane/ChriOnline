package chrionline;

import chrionline.gui.MainWindow;
import chrionline.util.DemonstrationTls;
import javax.net.ssl.SSLException;

/**
 * Point d'entrée principal — ChriOnline E-Commerce
 *
 * Lance l'interface graphique Swing.
 * Le serveur TCP reste disponible séparément via chrionline.server.Serveur
 *
 * Usage :
 *   java -cp out chrionline.App         → Interface graphique
 *   java -cp out chrionline.server.Serveur → Serveur TCP (port 9090)
 *   java -cp out chrionline.client.Client  → Client console TCP
 */
public class App {
    public static void main(String[] args) {
        if (args.length == 1 && "--demo-tls".equals(args[0])) {
            try {
                DemonstrationTls.executer();
            } catch (SSLException | IllegalStateException e) {
                System.err.println("Démonstration TLS : " + e.getMessage());
                System.exit(1);
            }
            return;
        }
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║     ChriOnline — Application E-Commerce  ║");
        System.out.println("║     Interface Graphique Swing             ║");
        System.out.println("║     UAE-ENSATé 2026                       ║");
        System.out.println("╚══════════════════════════════════════════╝");
        System.out.println("Démarrage de l'interface graphique...");
        MainWindow.launch();
    }
}
