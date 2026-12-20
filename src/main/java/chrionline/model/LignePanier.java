package chrionline.model;

/**
 * Entité LignePanier — ChriOnline
 * Représente un article dans le panier avec sa quantité et son sous-total.
 *
 * ╔══════════════════════════════════════════════════════╗
 * ║  👤 Amine    : afficherLigne()      0.5h [Opt]       ║
 * ║  👤 Oussama  : calculerSousTotal()  0.5h [Req]       ║
 * ╚══════════════════════════════════════════════════════╝
 */
public class LignePanier {

    private int     idLignePanier;
    private Produit produit;
    private int     quantite;
    private double  sousTotal;

    public LignePanier() {}

    public LignePanier(int idLignePanier, Produit produit, int quantite) {
        this.idLignePanier = idLignePanier;
        this.produit       = produit;
        this.quantite      = quantite;
        this.sousTotal     = calculerSousTotal();
    }

    // ── Méthode obligatoire (👤 Oussama) ────────────────────────────────
    // ATTENTION : calculerSousTotal() est codée par Oussama, pas Amine.
    // Le stub ci-dessous est fourni uniquement pour que le projet compile.

    /**
     * Calcule le sous-total de cette ligne (quantité × prix unitaire).
     * Codée par : 👤 Oussama
     * @return sous-total en MAD
     */
    public double calculerSousTotal() {
        if (produit == null) return 0.0;
        this.sousTotal = quantite * produit.getPrix();
        return this.sousTotal;
    }

    // ── Méthode facultative (👤 Amine) ───────────────────────────────────

    /**
     * Affiche un résumé lisible de la ligne panier sur la console.
     * Format : "[ID] Nom x Qté  =  SousTotal MAD"
     * Codée par : 👤 Amine
     */
    public void afficherLigne() {
        String ligne = String.format(
            "[LP-%03d] %-25s x%d  =  %.2f MAD",
            idLignePanier,
            produit != null ? produit.getNom() : "(produit inconnu)",
            quantite,
            sousTotal
        );
        System.out.println(ligne);
    }

    // ── Méthode facultative (👤 Abderrahmane) ────────────────────────────

    /**
     * Met à jour la quantité d'une ligne panier et recalcule automatiquement
     * son sous-total.
     * Codée par : 👤 Abderrahmane
     *
     * @param nouvelleQuantite nouvelle quantité (doit être > 0)
     * @return sous-total recalculé, ou -1 si la quantité est invalide
     */
    public double mettreAJourQuantite(int nouvelleQuantite) {
        if (nouvelleQuantite <= 0) {
            System.out.println("[ERREUR] La quantité doit être strictement positive.");
            return -1;
        }
        this.quantite = nouvelleQuantite;
        return calculerSousTotal();
    }

    // ── Getters / Setters ────────────────────────────────────────────────

    public int     getIdLignePanier()              { return idLignePanier; }
    public void    setIdLignePanier(int id)        { this.idLignePanier = id; }
    public Produit getProduit()                    { return produit; }
    public void    setProduit(Produit p)           { this.produit = p; calculerSousTotal(); }
    public int     getQuantite()                   { return quantite; }
    public void    setQuantite(int q)              { this.quantite = q; calculerSousTotal(); }
    public double  getSousTotal()                  { return sousTotal; }

    @Override
    public String toString() {
        return "LignePanier{produit='" + (produit != null ? produit.getNom() : "?")
                + "', qte=" + quantite + ", sousTotal=" + sousTotal + '}';
    }
}
