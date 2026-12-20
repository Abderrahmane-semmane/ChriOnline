package chrionline.server;

/**
 * Protocole de communication TCP — ChriOnline
 *
 * Format des messages : "COMMANDE|param1|param2|..."
 * Le serveur répond toujours : "OK|données" ou "ERREUR|message"
 */
public class Protocol {

    // ── Commandes client → serveur ───────────────────────────────────────
    public static final String INSCRIRE          = "INSCRIRE";        // INSCRIRE|nom|email|mdp|adresse
    public static final String CONNECTER         = "CONNECTER";       // CONNECTER|email|mdp
    public static final String DECONNECTER       = "DECONNECTER";     // DECONNECTER|token
    public static final String LISTER_PRODUITS   = "LISTER_PRODUITS"; // LISTER_PRODUITS
    public static final String RECHERCHER        = "RECHERCHER";      // RECHERCHER|motCle|categorie|prixMin|prixMax
    public static final String AJOUTER_PANIER    = "AJOUTER_PANIER";  // AJOUTER_PANIER|token|idProduit|quantite
    public static final String VOIR_PANIER       = "VOIR_PANIER";     // VOIR_PANIER|token
    public static final String PASSER_COMMANDE   = "PASSER_COMMANDE"; // PASSER_COMMANDE|token
    public static final String PAYER             = "PAYER";           // PAYER|token|idCommande|mode
    public static final String HISTORIQUE        = "HISTORIQUE";      // HISTORIQUE|token
    public static final String QUITTER           = "QUITTER";         // QUITTER

    // ── Réponses serveur → client ────────────────────────────────────────
    public static final String OK     = "OK";
    public static final String ERREUR = "ERREUR";

    public static final String SEP = "|";   // séparateur de champs
    public static final String LF  = "\n";  // fin de message

    /** Construit un message OK avec données. */
    public static String ok(String data) {
        return OK + SEP + data + LF;
    }

    /** Construit un message d'erreur. */
    public static String erreur(String message) {
        return ERREUR + SEP + message + LF;
    }

    /** Découpe un message reçu en tableau de champs. */
    public static String[] parser(String message) {
        return message.trim().split("\\" + SEP);
    }
}
