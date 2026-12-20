package chrionline.util;

import chrionline.model.Utilisateur;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gestionnaire de sessions utilisateurs (stockage en mémoire).
 * Chaque session est identifiée par un token UUID unique.
 *
 * Utilisé par :
 *   - UtilisateurService.inscription()   → crée la session après inscription
 *   - UtilisateurService.deconnexion()   → supprime la session
 *   - UtilisateurService.gererSession()  → vérifie / renouvelle / expire
 */
public class SessionManager {

    /** Durée de validité d'une session en minutes */
    private static final int DUREE_SESSION_MINUTES = 30;

    private static final SessionManager INSTANCE = new SessionManager();

    // token → [Utilisateur, expiration]
    private final Map<String, SessionEntry> sessions = new ConcurrentHashMap<>();

    private SessionManager() {}

    public static SessionManager getInstance() { return INSTANCE; }

    // ── API publique ─────────────────────────────────────────────────────

    /**
     * Crée une nouvelle session pour l'utilisateur et retourne le token.
     */
    public String creerSession(Utilisateur utilisateur) {
        // Invalide toute session précédente du même utilisateur
        sessions.entrySet().removeIf(e ->
            e.getValue().utilisateur.getIdUtilisateur() == utilisateur.getIdUtilisateur());

        String token      = UUID.randomUUID().toString();
        LocalDateTime exp = LocalDateTime.now().plusMinutes(DUREE_SESSION_MINUTES);
        sessions.put(token, new SessionEntry(utilisateur, exp));
        utilisateur.setTokenSession(token);
        System.out.println("[SESSION] Session créée pour " + utilisateur.getEmail()
                + " → token=" + token.substring(0, 8) + "...");
        return token;
    }

    /**
     * Invalide et supprime la session correspondant au token.
     * @return true si une session existait et a été supprimée
     */
    public boolean supprimerSession(String token) {
        if (token == null) return false;
        SessionEntry entry = sessions.remove(token);
        if (entry != null) {
            entry.utilisateur.setTokenSession(null);
            System.out.println("[SESSION] Session supprimée pour "
                    + entry.utilisateur.getEmail());
            return true;
        }
        return false;
    }

    /**
     * Vérifie si le token est valide et non expiré.
     * Si valide, renouvelle automatiquement l'expiration (sliding window).
     * @return l'Utilisateur associé, ou null si invalide/expiré
     */
    public Utilisateur verifierEtRenouveler(String token) {
        if (token == null) return null;
        SessionEntry entry = sessions.get(token);
        if (entry == null) return null;

        if (LocalDateTime.now().isAfter(entry.expiration)) {
            sessions.remove(token);
            entry.utilisateur.setTokenSession(null);
            System.out.println("[SESSION] Session expirée et supprimée.");
            return null;
        }
        // Renouvellement (sliding window)
        entry.expiration = LocalDateTime.now().plusMinutes(DUREE_SESSION_MINUTES);
        return entry.utilisateur;
    }

    /**
     * Retourne le nombre de sessions actives (utile pour le monitoring).
     */
    public int compterSessionsActives() {
        // Purge les sessions expirées au passage
        sessions.entrySet().removeIf(e ->
            LocalDateTime.now().isAfter(e.getValue().expiration));
        return sessions.size();
    }

    // ── Classe interne ───────────────────────────────────────────────────

    private static class SessionEntry {
        final Utilisateur utilisateur;
        LocalDateTime     expiration;

        SessionEntry(Utilisateur u, LocalDateTime exp) {
            this.utilisateur = u;
            this.expiration  = exp;
        }
    }
}
