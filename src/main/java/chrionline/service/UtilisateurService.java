package chrionline.service;

import chrionline.model.Utilisateur;
import chrionline.util.PasswordUtil;
import chrionline.util.SessionManager;

import chrionline.service.CommandeService;
import java.util.ArrayList;
import java.util.List;

/**
 * Service Utilisateur — ChriOnline
 *
 * ╔══════════════════════════════════════════════════════╗
 * ║  Tâches 👤 Amine                                     ║
 * ║  • inscription()   2h  [obligatoire]                 ║
 * ║  • deconnexion()   1h  [obligatoire]                 ║
 * ║  • gererSession()  1h  [facultatif]                  ║
 * ╚══════════════════════════════════════════════════════╝
 *
 * NOTE : connexion() est codée par 👤 Abderrahmane.
 * Ce service expose néanmoins un DAO simulé (liste en mémoire)
 * pour que les méthodes de X soient autonomes et testables.
 */
public class UtilisateurService {

    // ── DAO simulé (en mémoire — à remplacer par JDBC) ──────────────────
    private final List<Utilisateur> utilisateursDB = new ArrayList<>();
    private int nextId = 1;

    private final SessionManager sessionManager = SessionManager.getInstance();

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — inscription()                    [👤 Amine]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Enregistre un nouvel utilisateur après validation complète des données.
     *
     * Validations effectuées :
     *   1. Aucun champ vide
     *   2. Format email valide (contient '@' et '.')
     *   3. Mot de passe ≥ 8 caractères
     *   4. Email non déjà utilisé dans la base
     *
     * Le mot de passe est hashé (SHA-256) avant stockage.
     * Une session est ouverte automatiquement après inscription réussie.
     *
     * @param nom        nom complet
     * @param email      adresse email (identifiant unique)
     * @param motDePasse mot de passe brut (sera hashé)
     * @param adresse    adresse de livraison
     * @return Utilisateur créé avec session ouverte, ou null si échec
     */
    public Utilisateur inscription(String nom, String email,
                                   String motDePasse, String adresse) {

        System.out.println("\n[INSCRIPTION] Tentative pour : " + email);

        // ── 1. Validation : champs non vides ────────────────────────────
        if (estVide(nom) || estVide(email) || estVide(motDePasse) || estVide(adresse)) {
            System.out.println("[ERREUR] Tous les champs sont obligatoires.");
            return null;
        }

        // ── 2. Validation : format email ────────────────────────────────
        if (!email.contains("@") || !email.contains(".")) {
            System.out.println("[ERREUR] Format d'email invalide : " + email);
            return null;
        }

        // ── 3. Validation : longueur mot de passe ───────────────────────
        if (motDePasse.length() < 8) {
            System.out.println("[ERREUR] Le mot de passe doit contenir au moins 8 caractères.");
            return null;
        }

        // ── 4. Validation : email unique ─────────────────────────────────
        boolean emailExiste = utilisateursDB.stream()
                .anyMatch(u -> u.getEmail().equalsIgnoreCase(email));
        if (emailExiste) {
            System.out.println("[ERREUR] L'email '" + email + "' est déjà utilisé.");
            return null;
        }

        // ── 5. Création et stockage ──────────────────────────────────────
        String hashMdp  = PasswordUtil.hash(motDePasse);
        Utilisateur user = new Utilisateur(nextId++, nom, email, hashMdp, adresse, "client");
        utilisateursDB.add(user);

        // ── 6. Ouverture de session automatique ──────────────────────────
        sessionManager.creerSession(user);

        System.out.println("[INSCRIPTION] Succès ! Utilisateur créé : " + user);
        return user;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — deconnexion()                    [👤 Amine]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Ferme la session active de l'utilisateur.
     * Invalide le token côté serveur et met à null le token dans l'objet.
     *
     * @param utilisateur l'utilisateur à déconnecter
     * @return true si la session a été trouvée et supprimée
     */
    public boolean deconnexion(Utilisateur utilisateur) {

        System.out.println("\n[DECONNEXION] Demande pour : "
                + (utilisateur != null ? utilisateur.getEmail() : "null"));

        if (utilisateur == null) {
            System.out.println("[ERREUR] Utilisateur null, déconnexion impossible.");
            return false;
        }

        String token = utilisateur.getTokenSession();
        if (token == null) {
            System.out.println("[INFO] Utilisateur déjà déconnecté.");
            return false;
        }

        boolean ok = sessionManager.supprimerSession(token);
        if (ok) {
            System.out.println("[DECONNEXION] Succès. Session fermée pour : "
                    + utilisateur.getEmail());
        } else {
            System.out.println("[WARN] Token introuvable en session manager.");
        }
        return ok;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — gererSession()                   [👤 Amine]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Vérifie et gère le cycle de vie de la session d'un utilisateur.
     *
     * Comportement :
     *   - Si le token est valide et non expiré → renouvelle l'expiration (sliding)
     *     et retourne l'utilisateur.
     *   - Si le token est expiré → supprime la session, retourne null.
     *   - Si le token est null  → retourne null (pas de session active).
     *
     * Affiche également des statistiques sur les sessions actives.
     *
     * @param token  le token de session à vérifier
     * @return l'Utilisateur si session valide, null sinon
     */
    public Utilisateur gererSession(String token) {

        System.out.println("\n[SESSION] Vérification du token : "
                + (token != null ? token.substring(0, Math.min(8, token.length())) + "..." : "null"));

        if (token == null || token.isBlank()) {
            System.out.println("[SESSION] Aucun token fourni.");
            return null;
        }

        Utilisateur user = sessionManager.verifierEtRenouveler(token);

        if (user == null) {
            System.out.println("[SESSION] Token invalide ou expiré.");
        } else {
            System.out.println("[SESSION] Session valide pour : " + user.getEmail()
                    + " | Sessions actives : " + sessionManager.compterSessionsActives());
        }

        return user;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — connexion()                  [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Authentifie un utilisateur via login/mot de passe et ouvre une session
     * sécurisée côté serveur.
     *
     * Étapes :
     *   1. Validation des champs non vides
     *   2. Recherche par email
     *   3. Comparaison du mot de passe hashé (SHA-256)
     *   4. Création du token de session et association à l'utilisateur
     *
     * @param email      adresse email de l'utilisateur
     * @param motDePasse mot de passe brut (sera hashé pour comparaison)
     * @return Utilisateur avec session ouverte, ou null si échec
     */
    public Utilisateur connexion(String email, String motDePasse) {

        System.out.println("\n[CONNEXION] Tentative pour : " + email);

        // ── 1. Validation des champs ─────────────────────────────────────
        if (estVide(email) || estVide(motDePasse)) {
            System.out.println("[ERREUR] Email et mot de passe sont obligatoires.");
            return null;
        }

        // ── 2. Recherche de l'utilisateur ────────────────────────────────
        Utilisateur user = trouverParEmail(email);
        if (user == null) {
            System.out.println("[ERREUR] Aucun compte trouvé pour : " + email);
            return null;
        }

        // ── 3. Vérification du mot de passe hashé ────────────────────────
        String hashFourni = PasswordUtil.hash(motDePasse);
        if (!hashFourni.equals(user.getMotDePasse())) {
            System.out.println("[ERREUR] Mot de passe incorrect pour : " + email);
            return null;
        }

        // ── 4. Ouverture de session ───────────────────────────────────────
        sessionManager.creerSession(user);
        System.out.println("[CONNEXION] Succès ! Session ouverte pour : " + user);
        return user;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — modification()                   [👤 Oussama]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Permet à l'utilisateur de mettre à jour ses informations personnelles
     * (nom, email, adresse). Seuls les champs non-null et non-vides sont modifiés.
     *
     * Validations :
     *   1. Utilisateur trouvé par ID
     *   2. Nouveau email valide s'il est fourni
     *   3. Nouveau email non déjà pris par un autre compte
     *
     * @param idUtilisateur  ID de l'utilisateur à modifier
     * @param nouveauNom     nouveau nom (null pour ne pas changer)
     * @param nouvelEmail    nouvel email (null pour ne pas changer)
     * @param nouvelleAdresse nouvelle adresse (null pour ne pas changer)
     * @return Utilisateur mis à jour, ou null si échec
     */
    public Utilisateur modification(int idUtilisateur, String nouveauNom,
                                    String nouvelEmail, String nouvelleAdresse) {

        System.out.println("\n[MODIFICATION] Utilisateur #" + idUtilisateur);

        // ── 1. Recherche de l'utilisateur ────────────────────────────────
        Utilisateur user = trouverParId(idUtilisateur);
        if (user == null) {
            System.out.println("[ERREUR] Utilisateur introuvable : #" + idUtilisateur);
            return null;
        }

        // ── 2. Validation et mise à jour du nom ──────────────────────────
        if (!estVide(nouveauNom)) {
            user.setNom(nouveauNom.trim());
            System.out.println("[MODIFICATION] Nom mis à jour : " + user.getNom());
        }

        // ── 3. Validation et mise à jour de l'email ──────────────────────
        if (!estVide(nouvelEmail)) {
            if (!nouvelEmail.contains("@") || !nouvelEmail.contains(".")) {
                System.out.println("[ERREUR] Format email invalide : " + nouvelEmail);
                return null;
            }
            boolean emailPris = utilisateursDB.stream()
                    .anyMatch(u -> u.getEmail().equalsIgnoreCase(nouvelEmail)
                                && u.getIdUtilisateur() != idUtilisateur);
            if (emailPris) {
                System.out.println("[ERREUR] Cet email est déjà utilisé : " + nouvelEmail);
                return null;
            }
            user.setEmail(nouvelEmail.trim());
            System.out.println("[MODIFICATION] Email mis à jour : " + user.getEmail());
        }

        // ── 4. Mise à jour de l'adresse ──────────────────────────────────
        if (!estVide(nouvelleAdresse)) {
            user.setAdresse(nouvelleAdresse.trim());
            System.out.println("[MODIFICATION] Adresse mise à jour : " + user.getAdresse());
        }

        System.out.println("[MODIFICATION] Succès : " + user);
        return user;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — suppression()                [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Supprime définitivement le compte utilisateur et toutes ses données
     * associées de la base. Ferme également la session active si elle existe.
     *
     * @param idUtilisateur ID de l'utilisateur à supprimer
     * @return true si la suppression a réussi, false sinon
     */
    public boolean suppression(int idUtilisateur) {

        System.out.println("\n[SUPPRESSION] Demande pour utilisateur #" + idUtilisateur);

        Utilisateur user = trouverParId(idUtilisateur);
        if (user == null) {
            System.out.println("[ERREUR] Utilisateur introuvable : #" + idUtilisateur);
            return false;
        }

        // Fermeture de la session active si présente
        if (user.getTokenSession() != null) {
            sessionManager.supprimerSession(user.getTokenSession());
            System.out.println("[SUPPRESSION] Session active fermée.");
        }

        utilisateursDB.removeIf(u -> u.getIdUtilisateur() == idUtilisateur);
        System.out.println("[SUPPRESSION] Compte supprimé définitivement : " + user.getEmail());
        return true;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — afficherProfil()                 [👤 Oussama]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Récupère et affiche les informations complètes du profil de
     * l'utilisateur connecté.
     *
     * @param idUtilisateur ID de l'utilisateur dont on affiche le profil
     * @return Utilisateur trouvé, ou null s'il n'existe pas
     */
    public Utilisateur afficherProfil(int idUtilisateur) {

        System.out.println("\n[PROFIL] Affichage du profil #" + idUtilisateur);

        Utilisateur user = trouverParId(idUtilisateur);
        if (user == null) {
            System.out.println("[ERREUR] Utilisateur introuvable : #" + idUtilisateur);
            return null;
        }

        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║        PROFIL UTILISATEUR            ║");
        System.out.println("╠══════════════════════════════════════╣");
        System.out.printf("║  %-10s : %-23s ║%n", "ID",       user.getIdUtilisateur());
        System.out.printf("║  %-10s : %-23s ║%n", "Nom",      user.getNom());
        System.out.printf("║  %-10s : %-23s ║%n", "Email",    user.getEmail());
        System.out.printf("║  %-10s : %-23s ║%n", "Adresse",  user.getAdresse());
        System.out.printf("║  %-10s : %-23s ║%n", "Rôle",     user.getRole());
        System.out.printf("║  %-10s : %-23s ║%n", "Créé le",
                user.getDateCreation() != null
                    ? user.getDateCreation().toLocalDate().toString()
                    : "N/A");
        System.out.printf("║  %-10s : %-23s ║%n", "Session",
                user.getTokenSession() != null ? "Active" : "Inactive");
        System.out.println("╚══════════════════════════════════════╝");

        return user;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — historiqueCommandes()            [👤 Oussama]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Retourne la liste de toutes les commandes passées par l'utilisateur.
     * Délègue au CommandeService pour récupérer les commandes filtrées par ID.
     *
     * @param idUtilisateur   ID de l'utilisateur
     * @param commandeService service de commandes pour la recherche
     * @return liste des commandes de l'utilisateur (peut être vide)
     */
    public java.util.List<chrionline.model.Commande> historiqueCommandes(
            int idUtilisateur, CommandeService commandeService) {

        System.out.println("\n[HISTORIQUE] Commandes de l'utilisateur #" + idUtilisateur);

        if (trouverParId(idUtilisateur) == null) {
            System.out.println("[ERREUR] Utilisateur introuvable : #" + idUtilisateur);
            return new ArrayList<>();
        }

        java.util.List<chrionline.model.Commande> commandes =
                commandeService.listerParUtilisateur(idUtilisateur);

        if (commandes.isEmpty()) {
            System.out.println("[HISTORIQUE] Aucune commande pour cet utilisateur.");
        } else {
            System.out.println("[HISTORIQUE] " + commandes.size() + " commande(s) trouvée(s) :");
            commandes.forEach(c -> System.out.println("  → " + c));
        }
        return commandes;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — reinitialiserMotDePasse()        [👤 Oussama]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Permet la réinitialisation du mot de passe via un code de vérification
     * à 6 chiffres généré aléatoirement et affiché en console (simulation).
     *
     * Étapes :
     *   1. Vérifie que l'email existe
     *   2. Génère un code à 6 chiffres (simulé — affiché en console)
     *   3. Vérifie le code fourni
     *   4. Valide le nouveau mot de passe (≥ 8 caractères)
     *   5. Remplace le mot de passe hashé en base
     *
     * @param email          email du compte à réinitialiser
     * @param codeVerif      code de vérification (fourni par l'utilisateur)
     * @param nouveauMdp     nouveau mot de passe brut
     * @param codeAttendu    code généré au préalable (pour la simulation)
     * @return true si la réinitialisation a réussi, false sinon
     */
    public boolean reinitialiserMotDePasse(String email, String codeVerif,
                                           String nouveauMdp, String codeAttendu) {

        System.out.println("\n[REINIT MDP] Demande pour : " + email);

        // ── 1. Vérification de l'email ───────────────────────────────────
        Utilisateur user = trouverParEmail(email);
        if (user == null) {
            System.out.println("[ERREUR] Aucun compte associé à : " + email);
            return false;
        }

        // ── 2. Vérification du code ──────────────────────────────────────
        if (estVide(codeVerif) || !codeVerif.equals(codeAttendu)) {
            System.out.println("[ERREUR] Code de vérification incorrect.");
            return false;
        }

        // ── 3. Validation du nouveau mot de passe ────────────────────────
        if (estVide(nouveauMdp) || nouveauMdp.length() < 8) {
            System.out.println("[ERREUR] Le nouveau mot de passe doit contenir au moins 8 caractères.");
            return false;
        }

        // ── 4. Mise à jour du mot de passe ───────────────────────────────
        user.setMotDePasse(PasswordUtil.hash(nouveauMdp));
        System.out.println("[REINIT MDP] Mot de passe réinitialisé avec succès pour : " + email);
        return true;
    }

    /**
     * Génère un code de vérification à 6 chiffres (simulation d'envoi par email/SMS).
     * En production, ce code serait envoyé par email ou SMS.
     *
     * @param email email du destinataire
     * @return code à 6 chiffres sous forme de String
     */
    public String genererCodeVerification(String email) {
        String code = String.format("%06d", (int)(Math.random() * 1_000_000));
        System.out.println("[REINIT MDP] Code de vérification généré pour "
                + email + " : " + code + " (simulé — normalement envoyé par email)");
        return code;
    }

    // ── Méthodes exposées pour les autres services ───────────────────────

    /** Recherche un utilisateur par son ID (utile pour les autres services). */
    public Utilisateur trouverParId(int id) {
        return utilisateursDB.stream()
                .filter(u -> u.getIdUtilisateur() == id)
                .findFirst().orElse(null);
    }

    /** Recherche un utilisateur par son email (utilisé par connexion — 👤 Abderrahmane). */
    public Utilisateur trouverParEmail(String email) {
        return utilisateursDB.stream()
                .filter(u -> u.getEmail().equalsIgnoreCase(email))
                .findFirst().orElse(null);
    }

    /** Liste tous les utilisateurs (admin). */
    public List<Utilisateur> listerTous() {
        return new ArrayList<>(utilisateursDB);
    }

    // ── Utilitaires privés ───────────────────────────────────────────────

    private boolean estVide(String s) {
        return s == null || s.trim().isEmpty();
    }
}
