package chrionline.model;

/**
 * Entité LigneCommande — ChriOnline
 * Capture le détail d'un produit dans une commande (prix figé au moment de l'achat).
 */
public class LigneCommande {

    private int     idLigneCommande;
    private Produit produit;
    private int     quantite;
    private double  prixUnitaire;  // figé au moment de la commande
    private double  sousTotal;

    public LigneCommande() {}

    public LigneCommande(int idLigneCommande, Produit produit, int quantite) {
        this.idLigneCommande = idLigneCommande;
        this.produit         = produit;
        this.quantite        = quantite;
        this.prixUnitaire    = produit != null ? produit.getPrix() : 0.0;
        this.sousTotal       = calculerSousTotal();
    }

    // ── Méthode obligatoire (👤 Abderrahmane) ────────────────────────────
    // ATTENTION : calculerSousTotal() est codée par Abderrahmane, pas Amine.
    // Le stub ci-dessous est fourni uniquement pour que le projet compile.

    /**
     * Calcule le sous-total de la ligne (quantité × prix unitaire figé).
     * Codée par : 👤 Abderrahmane
     * @return sous-total en MAD
     */
    public double calculerSousTotal() {
        this.sousTotal = quantite * prixUnitaire;
        return this.sousTotal;
    }

    // ── Méthode facultative (👤 Amine) ───────────────────────────────────

    /**
     * Affiche un résumé lisible de la ligne commande sur la console.
     * Format : "[ID] Nom  Qté x PrixU  =  SousTotal MAD"
     * Codée par : 👤 Amine
     */
    public void afficherLigne() {
        String ligne = String.format(
            "[LC-%03d] %-25s  %d x %.2f MAD  =  %.2f MAD",
            idLigneCommande,
            produit != null ? produit.getNom() : "(produit inconnu)",
            quantite,
            prixUnitaire,
            sousTotal
        );
        System.out.println(ligne);
    }

    // ── Getters / Setters ────────────────────────────────────────────────

    public int     getIdLigneCommande()            { return idLigneCommande; }
    public void    setIdLigneCommande(int id)      { this.idLigneCommande = id; }
    public Produit getProduit()                    { return produit; }
    public void    setProduit(Produit p)           { this.produit = p; }
    public int     getQuantite()                   { return quantite; }
    public void    setQuantite(int q)              { this.quantite = q; calculerSousTotal(); }
    public double  getPrixUnitaire()               { return prixUnitaire; }
    public void    setPrixUnitaire(double p)       { this.prixUnitaire = p; calculerSousTotal(); }
    public double  getSousTotal()                  { return sousTotal; }

    @Override
    public String toString() {
        return "LigneCommande{produit='" + (produit != null ? produit.getNom() : "?")
                + "', qte=" + quantite + ", prixU=" + prixUnitaire
                + ", sousTotal=" + sousTotal + '}';
    }
}
