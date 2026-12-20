package chrionline.util;

import chrionline.model.*;
import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Service de notifications simulées — ChriOnline
 * Simule l'envoi d'emails et SMS de confirmation.
 */
public class NotificationService {

    private static final List<String> historique = new ArrayList<>();
    private static final DateTimeFormatter FMT =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    /** Notification de confirmation de commande */
    public static String envoyerConfirmationCommande(Utilisateur u, Commande cmd) {
        String msg = String.format(
            "[EMAIL] À : %s | Sujet : Confirmation commande #%s\n" +
            "  Cher(e) %s, votre commande de %.2f MAD a été validée.\n" +
            "  N° commande : %s | Date : %s",
            u.getEmail(), cmd.getIdCommande().substring(0,8),
            u.getNom(), cmd.getMontantTotal(),
            cmd.getIdCommande().substring(0,8)+"...",
            LocalDateTime.now().format(FMT)
        );
        historique.add(msg);
        System.out.println("[NOTIF] " + msg);
        return msg;
    }

    /** Notification de confirmation de paiement */
    public static String envoyerConfirmationPaiement(Utilisateur u, Paiement p) {
        String mode = p.getModePaiement() == Paiement.ModePaiement.CARTE_BANCAIRE
            ? "Carte bancaire" : "Paiement fictif";
        String msg = String.format(
            "[EMAIL] À : %s | Sujet : Reçu de paiement\n" +
            "  Cher(e) %s, votre paiement de %.2f MAD (%s) a été accepté.\n" +
            "  N° transaction : %s | Date : %s",
            u.getEmail(), u.getNom(), p.getMontant(), mode,
            p.getIdPaiement().substring(0,8)+"...",
            LocalDateTime.now().format(FMT)
        );
        historique.add(msg);
        System.out.println("[NOTIF] " + msg);
        return msg;
    }

    /** Notification de changement de statut */
    public static String envoyerMiseAJourStatut(Utilisateur u, Commande cmd) {
        String msg = String.format(
            "[EMAIL] À : %s | Sujet : Mise à jour commande #%s\n" +
            "  Cher(e) %s, votre commande est maintenant : %s\n" +
            "  Date : %s",
            u.getEmail(), cmd.getIdCommande().substring(0,8),
            u.getNom(), cmd.getStatut().name(),
            LocalDateTime.now().format(FMT)
        );
        historique.add(msg);
        System.out.println("[NOTIF] " + msg);
        return msg;
    }

    public static List<String> getHistorique() { return Collections.unmodifiableList(historique); }
    public static void vider() { historique.clear(); }
}
