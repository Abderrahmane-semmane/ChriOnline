package chrionline.server;

import chrionline.dao.*;
import chrionline.db.DatabaseManager;
import chrionline.model.*;
import chrionline.service.*;
import chrionline.util.PasswordUtil;
import chrionline.util.SessionManager;

import java.io.*;
import javax.net.ssl.SSLSocket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * ClientHandler — Thread dédié à un client TCP connecté.
 * Traite les requêtes, appelle les services, renvoie les réponses.
 */
public class ClientHandler implements Runnable {

    private final SSLSocket      socket;
    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private final ProduitDAO     produitDAO     = new ProduitDAO();
    private final CommandeDAO    commandeDAO    = new CommandeDAO();
    private final PaiementDAO    paiementDAO    = new PaiementDAO();

    private final UtilisateurService utilisateurService = new UtilisateurService();
    private final ProduitService     produitService     = new ProduitService();
    private final PanierService      panierService      = new PanierService();

    private final SessionManager sessionManager = SessionManager.getInstance();

    // Panier en mémoire pour ce client (persiste le temps de la connexion)
    private Panier panierCourant = null;

    public ClientHandler(SSLSocket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        String clientAddr = socket.getInetAddress().getHostAddress();
        System.out.println("[SERVEUR] Nouveau client connecté : " + clientAddr);

        try {
            socket.setSoTimeout(5000);
            socket.startHandshake();
            socket.setSoTimeout(0);
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

                out.println(Protocol.ok("Bienvenue sur ChriOnline ! Tapez AIDE pour les commandes."));

                String ligne;
                while ((ligne = in.readLine()) != null) {
                    if (ligne.isBlank()) continue;
                    String reponse = traiterRequete(ligne.trim());
                    out.println(reponse);
                    if (ligne.startsWith(Protocol.QUITTER)) break;
                }
            }
        } catch (IOException e) {
            System.out.println("[SERVEUR] Client déconnecté : " + clientAddr);
        } finally {
            try { socket.close(); } catch (IOException ignored) {}
            System.out.println("[SERVEUR] Connexion fermée : " + clientAddr);
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // DISPATCHER PRINCIPAL
    // ════════════════════════════════════════════════════════════════════
    private String traiterRequete(String message) {
        String[] parts = Protocol.parser(message);
        String commande = parts[0].toUpperCase();


        return switch (commande) {
            case Protocol.INSCRIRE        -> traiterInscription(parts);
            case Protocol.CONNECTER       -> traiterConnexion(parts);
            case Protocol.DECONNECTER     -> traiterDeconnexion(parts);
            case Protocol.LISTER_PRODUITS -> traiterListeProduits();
            case Protocol.RECHERCHER      -> traiterRecherche(parts);
            case Protocol.AJOUTER_PANIER  -> traiterAjoutPanier(parts);
            case Protocol.VOIR_PANIER     -> traiterVoirPanier(parts);
            case Protocol.PASSER_COMMANDE -> traiterPasserCommande(parts);
            case Protocol.PAYER           -> traiterPaiement(parts);
            case Protocol.HISTORIQUE      -> traiterHistorique(parts);
            case Protocol.QUITTER         -> Protocol.ok("Au revoir !");
            default                       -> Protocol.erreur("Commande inconnue : " + commande);
        };
    }

    // ── INSCRIRE|nom|email|mdp|adresse ──────────────────────────────────
    private String traiterInscription(String[] p) {
        if (p.length < 5) return Protocol.erreur("Usage : INSCRIRE|nom|email|mdp|adresse");
        Utilisateur u = utilisateurService.inscription(p[1], p[2], p[3], p[4]);
        if (u == null) return Protocol.erreur("Inscription échouée. Email déjà utilisé ou données invalides.");
        int id = utilisateurDAO.inserer(u);
        if (id > 0) { u.setIdUtilisateur(id); panierCourant = panierService.chargerPanier(id); }
        return Protocol.ok("Inscription réussie ! Bienvenue " + u.getNom()
                + " | token=" + u.getTokenSession());
    }

    // ── CONNECTER|email|mdp ──────────────────────────────────────────────
    private String traiterConnexion(String[] p) {
        if (p.length < 3) return Protocol.erreur("Usage : CONNECTER|email|mdp");
        Utilisateur u = utilisateurDAO.authentifier(p[1], p[2]);
        if (u == null) return Protocol.erreur("Email ou mot de passe incorrect.");
        String token = sessionManager.creerSession(u);
        panierCourant = panierService.chargerPanier(u.getIdUtilisateur());
        return Protocol.ok("Connexion réussie ! Bonjour " + u.getNom() + " | token=" + token);
    }

    // ── DECONNECTER|token ────────────────────────────────────────────────
    private String traiterDeconnexion(String[] p) {
        if (p.length < 2) return Protocol.erreur("Usage : DECONNECTER|token");
        Utilisateur u = sessionManager.verifierEtRenouveler(p[1]);
        if (u == null) return Protocol.erreur("Session invalide ou expirée.");
        utilisateurService.deconnexion(u);
        panierCourant = null;
        return Protocol.ok("Déconnexion réussie. À bientôt !");
    }

    // ── LISTER_PRODUITS ──────────────────────────────────────────────────
    private String traiterListeProduits() {
        List<Produit> produits = produitDAO.listerDisponibles();
        if (produits.isEmpty()) return Protocol.ok("Aucun produit disponible.");
        StringBuilder sb = new StringBuilder("PRODUITS\n");
        sb.append(String.format("%-4s %-25s %-10s %-6s %-15s\n","ID","Nom","Prix(MAD)","Stock","Catégorie"));
        sb.append("-".repeat(65)).append("\n");
        for (Produit p : produits) {
            sb.append(String.format("%-4d %-25s %-10.2f %-6d %-15s\n",
                    p.getIdProduit(), p.getNom(), p.getPrix(), p.getStock(), p.getCategorie()));
        }
        return Protocol.ok(sb.toString());
    }

    // ── RECHERCHER|motCle|categorie|prixMin|prixMax ──────────────────────
    private String traiterRecherche(String[] p) {
        String motCle   = p.length > 1 ? p[1] : null;
        String cat      = p.length > 2 ? p[2] : null;
        double prixMin  = p.length > 3 ? parseDouble(p[3]) : 0;
        double prixMax  = p.length > 4 ? parseDouble(p[4]) : 0;
        List<Produit> res = produitDAO.rechercher(motCle, cat, prixMin, prixMax);
        if (res.isEmpty()) return Protocol.ok("Aucun produit trouvé.");
        StringBuilder sb = new StringBuilder();
        res.forEach(pr -> sb.append(pr.getIdProduit()).append(" - ")
                .append(pr.getNom()).append(" → ").append(pr.getPrix()).append(" MAD\n"));
        return Protocol.ok(sb.toString());
    }

    // ── AJOUTER_PANIER|token|idProduit|quantite ──────────────────────────
    private String traiterAjoutPanier(String[] p) {
        if (p.length < 4) return Protocol.erreur("Usage : AJOUTER_PANIER|token|idProduit|quantite");
        Utilisateur u = sessionManager.verifierEtRenouveler(p[1]);
        if (u == null) return Protocol.erreur("Session invalide. Veuillez vous reconnecter.");
        Produit produit = produitDAO.trouverParId(parseInt(p[2]));
        if (produit == null) return Protocol.erreur("Produit introuvable : " + p[2]);
        if (panierCourant == null) panierCourant = panierService.chargerPanier(u.getIdUtilisateur());
        boolean ok = panierService.ajouterProduit(panierCourant, produit, parseInt(p[3]));
        if (!ok) return Protocol.erreur("Impossible d'ajouter le produit (stock insuffisant ?).");
        return Protocol.ok("'" + produit.getNom() + "' ajouté au panier. Total : "
                + String.format("%.2f", panierCourant.getTotal()) + " MAD");
    }

    // ── VOIR_PANIER|token ────────────────────────────────────────────────
    private String traiterVoirPanier(String[] p) {
        if (p.length < 2) return Protocol.erreur("Usage : VOIR_PANIER|token");
        Utilisateur u = sessionManager.verifierEtRenouveler(p[1]);
        if (u == null) return Protocol.erreur("Session invalide.");
        if (panierCourant == null || panierCourant.getLignes().isEmpty())
            return Protocol.ok("Votre panier est vide.");
        StringBuilder sb = new StringBuilder("=== VOTRE PANIER ===\n");
        panierCourant.getLignes().forEach(l ->
            sb.append(String.format("  %-25s x%d  = %.2f MAD\n",
                l.getProduit().getNom(), l.getQuantite(), l.getSousTotal()))
        );
        sb.append(String.format("TOTAL : %.2f MAD", panierCourant.getTotal()));
        return Protocol.ok(sb.toString());
    }

    // ── PASSER_COMMANDE|token ────────────────────────────────────────────
    private String traiterPasserCommande(String[] p) {
        if (p.length < 2) return Protocol.erreur("Usage : PASSER_COMMANDE|token");
        Utilisateur u = sessionManager.verifierEtRenouveler(p[1]);
        if (u == null) return Protocol.erreur("Session invalide.");
        if (panierCourant == null || panierCourant.getLignes().isEmpty())
            return Protocol.erreur("Votre panier est vide.");

        String idCommande = UUID.randomUUID().toString();
        Commande commande = new Commande(idCommande, u.getIdUtilisateur());
        commande.setMontantTotal(panierCourant.getTotal());
        commandeDAO.inserer(commande);

        // Décrémenter le stock pour chaque ligne
        panierCourant.getLignes().forEach(ligne -> {
            Produit pr = ligne.getProduit();
            produitDAO.mettreAJourStock(pr.getIdProduit(), pr.getStock() - ligne.getQuantite());
        });

        panierCourant.getLignes().clear();
        panierCourant.setTotal(0);

        return Protocol.ok("Commande créée avec succès !\n"
                + "  ID Commande : " + idCommande + "\n"
                + "  Montant     : " + String.format("%.2f", commande.getMontantTotal()) + " MAD\n"
                + "  Prochaine étape -> PAYER|<token>|" + idCommande + "|CARTE_BANCAIRE");
    }

    // ── PAYER|token|idCommande|mode ──────────────────────────────────────
    private String traiterPaiement(String[] p) {
        if (p.length < 4) return Protocol.erreur("Usage : PAYER|token|idCommande|CARTE_BANCAIRE ou PAIEMENT_FICTIF");
        Utilisateur u = sessionManager.verifierEtRenouveler(p[1]);
        if (u == null) return Protocol.erreur("Session invalide.");
        Commande commande = commandeDAO.trouverParId(p[2]);
        if (commande == null) return Protocol.erreur("Commande introuvable : " + p[2]);

        Paiement.ModePaiement mode;
        try { mode = Paiement.ModePaiement.valueOf(p[3].toUpperCase()); }
        catch (Exception e) { return Protocol.erreur("Mode invalide. Utilisez CARTE_BANCAIRE ou PAIEMENT_FICTIF"); }

        String idPaiement = UUID.randomUUID().toString();
        Paiement paiement = new Paiement(idPaiement, p[2], u.getIdUtilisateur(), mode, commande.getMontantTotal());
        paiementDAO.inserer(paiement);

        // Simulation : toujours accepté
        paiementDAO.mettreAJourStatut(idPaiement, "ACCEPTE");
        commandeDAO.mettreAJourStatut(p[2], "VALIDEE");

        return Protocol.ok("✓ Paiement ACCEPTÉ !\n"
                + "  N° Reçu     : " + idPaiement + "\n"
                + "  N° Commande : " + p[2] + "\n"
                + "  Montant     : " + String.format("%.2f", commande.getMontantTotal()) + " MAD\n"
                + "  Mode        : " + mode + "\n"
                + "Merci pour votre achat sur ChriOnline !");
    }

    // ── HISTORIQUE|token ─────────────────────────────────────────────────
    private String traiterHistorique(String[] p) {
        if (p.length < 2) return Protocol.erreur("Usage : HISTORIQUE|token");
        Utilisateur u = sessionManager.verifierEtRenouveler(p[1]);
        if (u == null) return Protocol.erreur("Session invalide.");
        List<Commande> commandes = commandeDAO.listerParUtilisateur(u.getIdUtilisateur());
        if (commandes.isEmpty()) return Protocol.ok("Aucune commande trouvée.");
        StringBuilder sb = new StringBuilder("=== VOS COMMANDES ===\n");
        commandes.forEach(c -> sb.append(String.format(
                "  [%s] Statut: %-10s Montant: %.2f MAD\n",
                c.getIdCommande().substring(0,8)+"...", c.getStatut(), c.getMontantTotal())));
        return Protocol.ok(sb.toString());
    }

    // ── Utilitaires ──────────────────────────────────────────────────────
    private int    parseInt(String s)    { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; } }
    private double parseDouble(String s) { try { return Double.parseDouble(s.trim()); } catch (Exception e) { return 0; } }
}
