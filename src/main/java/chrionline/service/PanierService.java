package chrionline.service;

import chrionline.model.LignePanier;
import chrionline.model.Panier;
import chrionline.model.Produit;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class PanierService {

    private final Map<Integer, Panier> paniersDB          = new HashMap<>();
    private final Map<Integer, Panier> paniersSauvegardes = new HashMap<>();
    private int nextLigneId = 1;

    // ── ajouterProduit() ────────────────────────────────────────────────
    public boolean ajouterProduit(Panier panier, Produit produit, int quantite) {

        System.out.println("\n[PANIER] Ajout : "
                + (produit != null ? produit.getNom() : "null")
                + " x" + quantite);

        if (panier == null) {
            System.out.println("[ERREUR] Panier null.");
            return false;
        }
        if (produit == null) {
            System.out.println("[ERREUR] Produit null.");
            return false;
        }
        if (quantite <= 0) {
            System.out.println("[ERREUR] La quantite doit etre superieure a 0.");
            return false;
        }

        int dejaEnPanier = panier.getLignes().stream()
                .filter(l -> l.getProduit().getIdProduit() == produit.getIdProduit())
                .mapToInt(LignePanier::getQuantite)
                .sum();

        if (dejaEnPanier + quantite > produit.getStock()) {
            System.out.println("[ERREUR] Stock insuffisant. Disponible : "
                    + (produit.getStock() - dejaEnPanier)
                    + " | Demande : " + quantite);
            return false;
        }

        Optional<LignePanier> ligneExistante = panier.getLignes().stream()
                .filter(l -> l.getProduit().getIdProduit() == produit.getIdProduit())
                .findFirst();

        if (ligneExistante.isPresent()) {
            LignePanier ligne = ligneExistante.get();
            ligne.setQuantite(ligne.getQuantite() + quantite);
            System.out.println("[PANIER] Quantite mise a jour : " + ligne.getQuantite());
        } else {
            LignePanier nouvelleLigne = new LignePanier(nextLigneId++, produit, quantite);
            panier.getLignes().add(nouvelleLigne);
            System.out.println("[PANIER] Nouvelle ligne ajoutee : " + nouvelleLigne);
        }

        calculerTotal(panier);
        return true;
    }

    // ── calculerTotal() ─────────────────────────────────────────────────
    public double calculerTotal(Panier panier) {
        if (panier == null) return 0.0;
        double total = panier.getLignes().stream()
                .mapToDouble(LignePanier::calculerSousTotal)
                .sum();
        panier.setTotal(total);
        System.out.println("[PANIER] Total recalcule : " + String.format("%.2f", total) + " MAD");
        return total;
    }

    // ── sauvegarderPanier() — CORRIGE ───────────────────────────────────
    // BUG ORIGINAL : panier.getIdPanier() etait appele AVANT le check null
    //                => NullPointerException si panier == null
    // CORRECTION   : le check null est desormais EN PREMIER
    public boolean sauvegarderPanier(Panier panier) {

        if (panier == null) {
            System.out.println("[ERREUR] Impossible de sauvegarder un panier null.");
            return false;
        }

        // Acces aux champs seulement apres avoir verifie panier != null
        System.out.println("\n[PANIER] Sauvegarde du panier #" + panier.getIdPanier()
                + " pour utilisateur #" + panier.getIdUtilisateur());

        calculerTotal(panier);
        paniersDB.put(panier.getIdUtilisateur(), panier);
        paniersSauvegardes.put(panier.getIdUtilisateur(), panier);

        System.out.println("[PANIER] Sauvegarde OK — "
                + panier.getLignes().size() + " ligne(s), total = "
                + String.format("%.2f", panier.getTotal()) + " MAD");
        return true;
    }

    // ── chargerPanier() ─────────────────────────────────────────────────
    public Panier chargerPanier(int idUtilisateur) {
        Panier sauvegarde = paniersSauvegardes.get(idUtilisateur);
        if (sauvegarde != null) {
            System.out.println("[PANIER] Panier restaure pour utilisateur #" + idUtilisateur);
            return sauvegarde;
        }
        Panier nouveau = new Panier(idUtilisateur, idUtilisateur);
        paniersDB.put(idUtilisateur, nouveau);
        return nouveau;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — supprimerProduit()           [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Retire un produit spécifique du panier et recalcule automatiquement le total.
     *
     * @param panier    le panier concerné
     * @param idProduit identifiant du produit à retirer
     * @return true si le produit a été trouvé et supprimé, false sinon
     */
    public boolean supprimerProduit(Panier panier, int idProduit) {

        System.out.println("\n[PANIER] Suppression produit #" + idProduit);

        if (panier == null) {
            System.out.println("[ERREUR] Panier null.");
            return false;
        }

        boolean supprime = panier.getLignes()
                .removeIf(l -> l.getProduit() != null
                            && l.getProduit().getIdProduit() == idProduit);

        if (!supprime) {
            System.out.println("[ERREUR] Produit #" + idProduit
                    + " introuvable dans le panier.");
            return false;
        }

        calculerTotal(panier);
        System.out.println("[PANIER] Produit #" + idProduit
                + " retiré. Nouveau total : "
                + String.format("%.2f", panier.getTotal()) + " MAD");
        return true;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — vider()                      [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Supprime tous les produits du panier et remet le total à zéro.
     *
     * @param panier le panier à vider
     */
    public void vider(Panier panier) {

        System.out.println("\n[PANIER] Vidage du panier #"
                + (panier != null ? panier.getIdPanier() : "null"));

        if (panier == null) {
            System.out.println("[ERREUR] Panier null.");
            return;
        }

        int nbLignes = panier.getLignes().size();
        panier.getLignes().clear();
        panier.setTotal(0.0);

        System.out.println("[PANIER] Panier vidé. "
                + nbLignes + " article(s) supprimé(s). Total remis à 0.00 MAD.");
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — modifierQuantite()               [👤 Oussama]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Modifie la quantité d'un produit déjà présent dans le panier
     * sans le supprimer. Recalcule le total automatiquement.
     *
     * Si nouvelleQuantite == 0, le produit est retiré du panier.
     *
     * @param panier          le panier à modifier
     * @param idProduit       identifiant du produit
     * @param nouvelleQuantite nouvelle quantité souhaitée (0 = suppression)
     * @return true si modification réussie, false sinon
     */
    public boolean modifierQuantite(Panier panier, int idProduit, int nouvelleQuantite) {

        System.out.println("\n[PANIER] Modification quantité produit #" + idProduit
                + " → " + nouvelleQuantite);

        if (panier == null) {
            System.out.println("[ERREUR] Panier null.");
            return false;
        }
        if (nouvelleQuantite < 0) {
            System.out.println("[ERREUR] La quantité ne peut pas être négative.");
            return false;
        }

        // Suppression si quantité = 0
        if (nouvelleQuantite == 0) {
            return supprimerProduit(panier, idProduit);
        }

        Optional<LignePanier> ligneOpt = panier.getLignes().stream()
                .filter(l -> l.getProduit() != null
                          && l.getProduit().getIdProduit() == idProduit)
                .findFirst();

        if (ligneOpt.isEmpty()) {
            System.out.println("[ERREUR] Produit #" + idProduit
                    + " introuvable dans le panier.");
            return false;
        }

        LignePanier ligne = ligneOpt.get();

        // Vérification du stock disponible
        if (ligne.getProduit().getStock() < nouvelleQuantite) {
            System.out.println("[ERREUR] Stock insuffisant pour la quantité demandée. "
                    + "Disponible : " + ligne.getProduit().getStock());
            return false;
        }

        ligne.setQuantite(nouvelleQuantite);
        calculerTotal(panier);
        System.out.println("[PANIER] Quantité mise à jour : " + nouvelleQuantite
                + " | Nouveau total : "
                + String.format("%.2f", panier.getTotal()) + " MAD");
        return true;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — appliquerCoupon()                [👤 Oussama]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Applique un code de réduction sur le total du panier et recalcule
     * le montant final.
     *
     * Codes valides (simulation) :
     *   "PROMO10"  → -10%
     *   "PROMO20"  → -20%
     *   "BIENVENUE"→ -15%
     *
     * @param panier      le panier auquel appliquer le coupon
     * @param codeCoupon  le code de réduction à valider
     * @return nouveau total après réduction, ou -1 si code invalide
     */
    public double appliquerCoupon(Panier panier, String codeCoupon) {

        System.out.println("\n[COUPON] Application du coupon : " + codeCoupon);

        if (panier == null) {
            System.out.println("[ERREUR] Panier null.");
            return -1;
        }
        if (codeCoupon == null || codeCoupon.trim().isEmpty()) {
            System.out.println("[ERREUR] Code coupon vide.");
            return -1;
        }

        // Table des coupons valides et leurs réductions (en %)
        java.util.Map<String, Double> couponsValides = new java.util.HashMap<>();
        couponsValides.put("PROMO10",   10.0);
        couponsValides.put("PROMO20",   20.0);
        couponsValides.put("BIENVENUE", 15.0);

        Double reduction = couponsValides.get(codeCoupon.toUpperCase().trim());
        if (reduction == null) {
            System.out.println("[ERREUR] Code coupon invalide ou expiré : " + codeCoupon);
            return -1;
        }

        calculerTotal(panier);
        double totalAvant = panier.getTotal();
        double montantReduction = totalAvant * (reduction / 100.0);
        double totalApres = totalAvant - montantReduction;
        panier.setTotal(totalApres);

        System.out.printf("[COUPON] Réduction de %.0f%% appliquée : "
                + "-%.2f MAD | Nouveau total : %.2f MAD%n",
                reduction, montantReduction, totalApres);

        return totalApres;
    }

    // ── afficherRecapitulatif() ──────────────────────────────────────────
    public void afficherRecapitulatif(Panier panier) {

        System.out.println("\n" + "=".repeat(60));
        System.out.println("  RECAPITULATIF DU PANIER");
        System.out.println("=".repeat(60));

        if (panier == null || panier.getLignes().isEmpty()) {
            System.out.println("  Votre panier est vide.");
            System.out.println("=".repeat(60));
            return;
        }

        System.out.println("  Panier #" + panier.getIdPanier()
                + " | Utilisateur #" + panier.getIdUtilisateur()
                + " | Cree le : " + panier.getDateCreation()
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        System.out.println("-".repeat(60));
        System.out.printf("  %-5s %-25s %6s  %10s  %12s%n",
                "ID", "Produit", "Qte", "Prix unit.", "Sous-total");
        System.out.println("-".repeat(60));

        for (LignePanier ligne : panier.getLignes()) {
            System.out.printf("  %-5s %-25s %6d  %10.2f  %12.2f MAD%n",
                    "LP-" + String.format("%03d", ligne.getIdLignePanier()),
                    ligne.getProduit() != null ? ligne.getProduit().getNom() : "?",
                    ligne.getQuantite(),
                    ligne.getProduit() != null ? ligne.getProduit().getPrix() : 0.0,
                    ligne.calculerSousTotal());
        }

        System.out.println("-".repeat(60));
        System.out.printf("  %-39s %12.2f MAD%n",
                "TOTAL (" + panier.getLignes().size() + " article(s))",
                panier.getTotal());
        System.out.println("=".repeat(60));
    }
}
