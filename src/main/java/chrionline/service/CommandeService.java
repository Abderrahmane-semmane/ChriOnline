package chrionline.service;

import chrionline.model.Commande;
import chrionline.model.Commande.Statut;
import chrionline.model.LigneCommande;
import chrionline.model.LignePanier;
import chrionline.model.Panier;
import chrionline.model.Produit;
import chrionline.util.NotificationService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service Commande — ChriOnline
 *
 * ╔══════════════════════════════════════════════════════╗
 * ║  Tâches 👤 Amine                                   ║
 * ║  • modifierStatut()    1.0h  [facultatif]            ║
 * ╚══════════════════════════════════════════════════════╝
 *
 * Rappel :  créer / valider / annulerCommande / genererID → 👤 Abderrahmane & Z
 *           suivreStatut / genererFacture / envoyerConfirmation → Z & Y
 */
public class CommandeService {

    // ── DAO simulé ───────────────────────────────────────────────────────
    private final Map<String, Commande> commandesDB = new HashMap<>();

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — genererID()                  [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Génère un identifiant unique (UUID) pour chaque commande
     * afin d'assurer sa traçabilité.
     *
     * @return UUID sous forme de String
     */
    public String genererID() {
        String id = java.util.UUID.randomUUID().toString();
        System.out.println("[COMMANDE] ID généré : " + id);
        return id;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — creer()                      [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Génère une nouvelle commande à partir du contenu du panier validé
     * par l'utilisateur. Convertit chaque LignePanier en LigneCommande
     * en figeant le prix au moment de la commande.
     *
     * @param panier          panier de l'utilisateur
     * @param idUtilisateur   ID de l'utilisateur passant la commande
     * @return Commande créée et enregistrée, ou null si le panier est vide
     */
    public Commande creer(Panier panier, int idUtilisateur) {

        System.out.println("\n[COMMANDE] Création depuis le panier de l'utilisateur #"
                + idUtilisateur);

        if (panier == null || panier.getLignes().isEmpty()) {
            System.out.println("[ERREUR] Impossible de créer une commande depuis un panier vide.");
            return null;
        }

        String idCommande = genererID();
        Commande commande = new Commande(idCommande, idUtilisateur);

        int ligneId = 1;
        for (LignePanier lp : panier.getLignes()) {
            LigneCommande lc = new LigneCommande(ligneId++, lp.getProduit(), lp.getQuantite());
            commande.getLignes().add(lc);
        }

        // Calcul du montant total
        double total = commande.getLignes().stream()
                .mapToDouble(LigneCommande::calculerSousTotal)
                .sum();
        commande.setMontantTotal(total);

        enregistrer(commande);
        System.out.println("[COMMANDE] Créée avec succès : " + commande);
        System.out.println("[COMMANDE] " + commande.getLignes().size()
                + " ligne(s) | Montant total : "
                + String.format("%.2f", total) + " MAD");

        return commande;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — valider()                    [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Vérifie la cohérence des données, confirme la disponibilité du stock
     * et valide la commande (passage à statut VALIDEE).
     *
     * Vérifications effectuées :
     *   1. Commande existante et en statut EN_ATTENTE
     *   2. Toutes les lignes ont des produits valides et des quantités > 0
     *   3. Montant total > 0
     *
     * @param idCommande identifiant de la commande à valider
     * @param produitService service produit pour vérification du stock
     * @return true si la commande est validée, false sinon
     */
    public boolean valider(String idCommande, chrionline.service.ProduitService produitService) {

        System.out.println("\n[COMMANDE] Validation de la commande : " + idCommande);

        Commande commande = trouverParId(idCommande);
        if (commande == null) {
            System.out.println("[ERREUR] Commande introuvable : " + idCommande);
            return false;
        }

        if (commande.getStatut() != Statut.EN_ATTENTE) {
            System.out.println("[ERREUR] La commande n'est pas en attente. Statut : "
                    + commande.getStatut());
            return false;
        }

        // Vérification de chaque ligne
        for (LigneCommande lc : commande.getLignes()) {
            if (lc.getProduit() == null || lc.getQuantite() <= 0) {
                System.out.println("[ERREUR] Ligne de commande invalide détectée.");
                return false;
            }
            // Vérification du stock en temps réel
            if (produitService != null) {
                Produit p = produitService.trouverParId(lc.getProduit().getIdProduit());
                if (p == null || p.getStock() < lc.getQuantite()) {
                    System.out.println("[ERREUR] Stock insuffisant pour : "
                            + lc.getProduit().getNom()
                            + " (demandé : " + lc.getQuantite()
                            + ", disponible : " + (p != null ? p.getStock() : 0) + ")");
                    return false;
                }
            }
        }

        if (commande.getMontantTotal() <= 0) {
            System.out.println("[ERREUR] Montant total invalide : " + commande.getMontantTotal());
            return false;
        }

        commande.setStatut(Statut.VALIDEE);
        System.out.println("[COMMANDE] Validée avec succès : " + commande);
        return true;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — annulerCommande()                [👤 Oussama]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Annule une commande existante, remet à jour le stock et déclenche
     * un remboursement si nécessaire.
     *
     * Règles :
     *   - Une commande LIVREE ne peut pas être annulée.
     *   - Si la commande est VALIDEE, le stock des produits est restauré.
     *
     * @param idCommande      identifiant de la commande à annuler
     * @param produitService  service produit pour restauration du stock
     * @return true si l'annulation a réussi, false sinon
     */
    public boolean annulerCommande(String idCommande,
                                   chrionline.service.ProduitService produitService) {

        System.out.println("\n[COMMANDE] Annulation de la commande : " + idCommande);

        Commande commande = trouverParId(idCommande);
        if (commande == null) {
            System.out.println("[ERREUR] Commande introuvable : " + idCommande);
            return false;
        }

        if (commande.getStatut() == Statut.LIVREE) {
            System.out.println("[ERREUR] Impossible d'annuler une commande déjà livrée.");
            return false;
        }

        if (commande.getStatut() == Statut.ANNULEE) {
            System.out.println("[INFO] La commande est déjà annulée.");
            return false;
        }

        // Restauration du stock si la commande avait été validée
        if (commande.getStatut() == Statut.VALIDEE
                || commande.getStatut() == Statut.EXPEDIEE) {
            if (produitService != null) {
                for (LigneCommande lc : commande.getLignes()) {
                    Produit p = produitService.trouverParId(lc.getProduit().getIdProduit());
                    if (p != null) {
                        p.setStock(p.getStock() + lc.getQuantite());
                        System.out.println("[STOCK] Restauré pour '"
                                + p.getNom() + "' : +" + lc.getQuantite()
                                + " → " + p.getStock() + " unités");
                    }
                }
            }
            System.out.println("[COMMANDE] Remboursement de "
                    + String.format("%.2f", commande.getMontantTotal())
                    + " MAD déclenché (simulé).");
        }

        commande.setStatut(Statut.ANNULEE);
        System.out.println("[COMMANDE] Annulée avec succès : " + commande);
        return true;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — suivreStatut()                   [👤 Oussama]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Retourne le statut actuel d'une commande
     * (EN_ATTENTE, VALIDEE, EXPEDIEE, LIVREE, ANNULEE).
     *
     * @param idCommande identifiant de la commande
     * @return statut actuel, ou null si la commande est introuvable
     */
    public Statut suivreStatut(String idCommande) {

        System.out.println("\n[COMMANDE] Suivi du statut : " + idCommande);

        Commande commande = trouverParId(idCommande);
        if (commande == null) {
            System.out.println("[ERREUR] Commande introuvable : " + idCommande);
            return null;
        }

        Statut statut = commande.getStatut();
        System.out.println("[COMMANDE] Statut actuel de '" + idCommande + "' : " + statut);

        // Affichage de la progression visuelle
        String[] etapes = {"EN_ATTENTE", "VALIDEE", "EXPEDIEE", "LIVREE"};
        StringBuilder barre = new StringBuilder("  Progression : ");
        boolean atteint = false;
        for (String etape : etapes) {
            if (statut.name().equals(etape)) {
                barre.append("[● ").append(etape).append("] ");
                atteint = true;
            } else if (!atteint) {
                barre.append("[✓ ").append(etape).append("] ");
            } else {
                barre.append("[ ").append(etape).append(" ] ");
            }
        }
        if (statut == Statut.ANNULEE) {
            System.out.println("  ✗ Commande ANNULÉE");
        } else {
            System.out.println(barre);
        }

        return statut;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — envoyerConfirmation()        [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Envoie une notification de confirmation de commande à l'utilisateur
     * après validation (simulation console).
     *
     * @param idCommande identifiant de la commande confirmée
     */
    public void envoyerConfirmation(String idCommande) {

        System.out.println("\n[CONFIRMATION] Envoi de confirmation pour : " + idCommande);

        Commande commande = trouverParId(idCommande);
        if (commande == null) {
            System.out.println("[ERREUR] Commande introuvable : " + idCommande);
            return;
        }

        System.out.println("╔══════════════════════════════════════════════╗");
        System.out.println("║       CONFIRMATION DE COMMANDE               ║");
        System.out.println("║            ChriOnline                        ║");
        System.out.println("╠══════════════════════════════════════════════╣");
        System.out.printf("║  N° Commande  : %-29s║%n",
                idCommande.length() > 28 ? idCommande.substring(0, 25) + "..." : idCommande);
        System.out.printf("║  Client #     : %-29d║%n", commande.getIdUtilisateur());
        System.out.printf("║  Statut       : %-29s║%n", commande.getStatut());
        System.out.printf("║  Articles     : %-29d║%n", commande.getLignes().size());
        System.out.printf("║  Total        : %-26.2f MAD║%n", commande.getMontantTotal());
        System.out.println("╠══════════════════════════════════════════════╣");
        System.out.println("║  ✓ Votre commande a été confirmée.           ║");
        System.out.println("║  Vous serez notifié à chaque étape.          ║");
        System.out.println("╚══════════════════════════════════════════════╝");
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — genererFacture()                 [👤 Oussama]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Génère une facture détaillée pour une commande validée avec tous
     * les articles et montants (affichage console — format texte).
     *
     * @param idCommande identifiant de la commande
     */
    public void genererFacture(String idCommande) {

        System.out.println("\n[FACTURE] Génération pour la commande : " + idCommande);

        Commande commande = trouverParId(idCommande);
        if (commande == null) {
            System.out.println("[ERREUR] Commande introuvable : " + idCommande);
            return;
        }

        java.time.format.DateTimeFormatter fmt =
                java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        System.out.println("\n" + "═".repeat(62));
        System.out.println("                  FACTURE — CHRIONLINE");
        System.out.println("═".repeat(62));
        System.out.printf("  %-18s : %s%n", "N° Facture",    idCommande);
        System.out.printf("  %-18s : %s%n", "Date",
                commande.getDateCommande().format(fmt));
        System.out.printf("  %-18s : %d%n", "Client #",      commande.getIdUtilisateur());
        System.out.printf("  %-18s : %s%n", "Statut",        commande.getStatut());
        System.out.println("─".repeat(62));
        System.out.printf("  %-30s %6s %10s %12s%n",
                "Article", "Qté", "Prix unit.", "Sous-total");
        System.out.println("─".repeat(62));

        for (LigneCommande lc : commande.getLignes()) {
            System.out.printf("  %-30s %6d %10.2f %10.2f MAD%n",
                    lc.getProduit() != null ? lc.getProduit().getNom() : "?",
                    lc.getQuantite(),
                    lc.getPrixUnitaire(),
                    lc.getSousTotal());
        }

        System.out.println("─".repeat(62));
        System.out.printf("  %-49s %10.2f MAD%n",
                "TOTAL (" + commande.getLignes().size() + " article(s))",
                commande.getMontantTotal());
        System.out.println("═".repeat(62));
        System.out.println("  Merci pour votre achat sur ChriOnline !");
        System.out.println("═".repeat(62));
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — modifierStatut()                 [👤 Amine]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Met à jour le statut d'une commande existante (réservé aux admins).
     *
     * Transitions autorisées (workflow linéaire) :
     *   EN_ATTENTE → VALIDEE → EXPEDIEE → LIVREE
     *   (tout statut) → ANNULEE  (sauf si déjà LIVREE)
     *
     * Validations :
     *   1. Commande trouvée par ID
     *   2. Nouveau statut différent de l'actuel
     *   3. Transition autorisée selon le workflow
     *
     * @param idCommande  identifiant de la commande
     * @param nouveauStatut nouveau statut à appliquer
     * @return true si mise à jour effectuée, false si refus
     */
    public boolean modifierStatut(String idCommande, Statut nouveauStatut) {

        System.out.println("\n[COMMANDE] Modification statut de '" + idCommande
                + "' → " + nouveauStatut);

        // ── 1. Recherche de la commande ──────────────────────────────────
        Commande commande = commandesDB.get(idCommande);
        if (commande == null) {
            System.out.println("[ERREUR] Commande introuvable : " + idCommande);
            return false;
        }

        Statut actuel = commande.getStatut();

        // ── 2. Pas de changement ─────────────────────────────────────────
        if (actuel == nouveauStatut) {
            System.out.println("[INFO] La commande est déjà au statut : " + actuel);
            return false;
        }

        // ── 3. Validation de la transition ───────────────────────────────
        if (!transitionAutorisee(actuel, nouveauStatut)) {
            System.out.println("[ERREUR] Transition interdite : "
                    + actuel + " → " + nouveauStatut);
            afficherTransitionsAutorisees(actuel);
            return false;
        }

        // ── 4. Application du changement ─────────────────────────────────
        Statut ancienStatut = commande.getStatut();
        commande.setStatut(nouveauStatut);

        System.out.println("[COMMANDE] Statut mis à jour : "
                + ancienStatut + " → " + nouveauStatut
                + " | Commande : " + idCommande);

        // Notification simulée
        System.out.println("[NOTIF] Notification envoyée à l'utilisateur #"
                + commande.getIdUtilisateur()
                + " : votre commande est maintenant " + nouveauStatut);

        return true;
    }

    // ── Workflow de transitions ──────────────────────────────────────────

    private boolean transitionAutorisee(Statut actuel, Statut nouveau) {
        // Annulation toujours possible sauf si déjà livrée
        if (nouveau == Statut.ANNULEE) {
            return actuel != Statut.LIVREE;
        }
        // Workflow linéaire EN_ATTENTE → VALIDEE → EXPEDIEE → LIVREE
        return switch (actuel) {
            case EN_ATTENTE -> nouveau == Statut.VALIDEE;
            case VALIDEE    -> nouveau == Statut.EXPEDIEE;
            case EXPEDIEE   -> nouveau == Statut.LIVREE;
            default         -> false;   // LIVREE, ANNULEE : terminal
        };
    }

    private void afficherTransitionsAutorisees(Statut actuel) {
        String autorisees = switch (actuel) {
            case EN_ATTENTE -> "VALIDEE, ANNULEE";
            case VALIDEE    -> "EXPEDIEE, ANNULEE";
            case EXPEDIEE   -> "LIVREE, ANNULEE";
            case LIVREE     -> "(aucune — statut terminal)";
            case ANNULEE    -> "(aucune — statut terminal)";
        };
        System.out.println("[INFO] Transitions autorisées depuis "
                + actuel + " : " + autorisees);
    }

    // ── Méthodes de support exposées aux autres services ─────────────────

    /** Enregistre une commande dans le DAO (appelé par 👤 Abderrahmane après création). */
    public void enregistrer(Commande commande) {
        if (commande != null && commande.getIdCommande() != null) {
            commandesDB.put(commande.getIdCommande(), commande);
        }
    }

    public Commande trouverParId(String id) {
        return commandesDB.get(id);
    }

    public List<Commande> listerParUtilisateur(int idUtilisateur) {
        List<Commande> result = new ArrayList<>();
        for (Commande c : commandesDB.values()) {
            if (c.getIdUtilisateur() == idUtilisateur) result.add(c);
        }
        return result;
    }

    public List<Commande> listerToutes() {
        return new ArrayList<>(commandesDB.values());
    }
}
