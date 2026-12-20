package chrionline.service;

import chrionline.model.Produit;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service Produit — ChriOnline
 *
 * ╔══════════════════════════════════════════════════════╗
 * ║  Tâches 👤 Amine                                     ║
 * ║  • ajouter()           1.5h  [obligatoire]           ║
 * ║  • consulter()         0.5h  [obligatoire]           ║
 * ║  • rechercherProduit() 1.0h  [facultatif]            ║
 * ╚══════════════════════════════════════════════════════╝
 */
public class ProduitService {

    // ── DAO simulé (en mémoire — à remplacer par JDBC) ──────────────────
    private final List<Produit> produitsDB = new ArrayList<>();
    private int nextId = 1;

    public ProduitService() {
        // Données de démonstration
        produitsDB.add(new Produit(nextId++, "Laptop Dell XPS",    "Ordinateur portable 15 pouces 16Go RAM", 8500.0, 10, "Informatique"));
        produitsDB.add(new Produit(nextId++, "Souris Logitech MX", "Souris sans fil ergonomique",           350.0,  25, "Informatique"));
        produitsDB.add(new Produit(nextId++, "Clavier Mécanique",  "Clavier RGB switches Cherry MX",       600.0,  15, "Informatique"));
        produitsDB.add(new Produit(nextId++, "Casque Sony WH-1000","Casque Bluetooth réduction de bruit",   1200.0, 8,  "Audio"));
        produitsDB.add(new Produit(nextId++, "Webcam Logitech C920","Webcam Full HD 1080p",                 450.0,  20, "Périphériques"));
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — ajouter()                        [👤 Amine]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Insère un nouveau produit dans le catalogue après validation.
     *
     * Validations :
     *   1. Nom non vide
     *   2. Prix strictement positif
     *   3. Stock ≥ 0
     *   4. Nom de produit unique (case-insensitive)
     *
     * @param nom         nom du produit
     * @param description description détaillée
     * @param prix        prix unitaire en MAD
     * @param stock       quantité initiale en stock
     * @param categorie   catégorie du produit
     * @return Produit créé, ou null si validation échouée
     */
    public Produit ajouter(String nom, String description,
                           double prix, int stock, String categorie) {

        System.out.println("\n[PRODUIT] Ajout : " + nom);

        // ── Validations ─────────────────────────────────────────────────
        if (estVide(nom)) {
            System.out.println("[ERREUR] Le nom du produit est obligatoire.");
            return null;
        }
        if (prix <= 0) {
            System.out.println("[ERREUR] Le prix doit être strictement positif.");
            return null;
        }
        if (stock < 0) {
            System.out.println("[ERREUR] Le stock ne peut pas être négatif.");
            return null;
        }
        boolean nomExiste = produitsDB.stream()
                .anyMatch(p -> p.getNom().equalsIgnoreCase(nom));
        if (nomExiste) {
            System.out.println("[ERREUR] Un produit avec ce nom existe déjà.");
            return null;
        }

        // ── Création ────────────────────────────────────────────────────
        Produit produit = new Produit(nextId++, nom, description, prix, stock,
                categorie != null ? categorie : "Général");
        produitsDB.add(produit);

        System.out.println("[PRODUIT] Ajouté avec succès : " + produit);
        return produit;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — consulter()                      [👤 Amine]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Retourne et affiche la liste complète des produits disponibles
     * (stock > 0) avec leurs informations de base.
     *
     * @return liste des produits en stock
     */
    public List<Produit> consulter() {

        System.out.println("\n[PRODUIT] Catalogue disponible :");
        System.out.println("─".repeat(65));
        System.out.printf("%-5s %-25s %-12s %-8s %-15s%n",
                "ID", "Nom", "Prix (MAD)", "Stock", "Catégorie");
        System.out.println("─".repeat(65));

        List<Produit> disponibles = produitsDB.stream()
                .filter(p -> p.getStock() > 0)
                .collect(Collectors.toList());

        if (disponibles.isEmpty()) {
            System.out.println("  Aucun produit disponible.");
        } else {
            disponibles.forEach(p -> System.out.printf(
                "%-5d %-25s %-12.2f %-8d %-15s%n",
                p.getIdProduit(), p.getNom(), p.getPrix(),
                p.getStock(), p.getCategorie()
            ));
        }
        System.out.println("─".repeat(65));
        System.out.println("  Total : " + disponibles.size() + " produit(s)");

        return disponibles;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — rechercherProduit()              [👤 Amine]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Recherche des produits selon un ou plusieurs critères combinables.
     *
     * Critères supportés (tous optionnels, null = ignoré) :
     *   • motCle    → correspondance partielle sur nom OU description (case-insensitive)
     *   • categorie → filtre exact sur la catégorie (case-insensitive)
     *   • prixMin   → prix ≥ prixMin  (0 ou négatif = ignoré)
     *   • prixMax   → prix ≤ prixMax  (0 ou négatif = ignoré)
     *
     * Les critères sont combinés avec un ET logique.
     *
     * @param motCle    mot-clé à rechercher dans nom/description
     * @param categorie catégorie exacte
     * @param prixMin   prix minimum (0 pour ignorer)
     * @param prixMax   prix maximum (0 pour ignorer)
     * @return liste des produits correspondants (peut être vide)
     */
    public List<Produit> rechercherProduit(String motCle, String categorie,
                                           double prixMin, double prixMax) {

        System.out.println("\n[RECHERCHE] motCle='" + motCle
                + "' | catégorie='" + categorie
                + "' | prix=[" + prixMin + " - " + prixMax + "]");

        List<Produit> resultats = produitsDB.stream()
            .filter(p -> {
                // Filtre mot-clé
                if (!estVide(motCle)) {
                    String kw = motCle.toLowerCase();
                    boolean matchNom  = p.getNom().toLowerCase().contains(kw);
                    boolean matchDesc = p.getDescription() != null
                            && p.getDescription().toLowerCase().contains(kw);
                    if (!matchNom && !matchDesc) return false;
                }
                // Filtre catégorie
                if (!estVide(categorie)
                        && !p.getCategorie().equalsIgnoreCase(categorie)) {
                    return false;
                }
                // Filtre prix min
                if (prixMin > 0 && p.getPrix() < prixMin) return false;
                // Filtre prix max
                if (prixMax > 0 && p.getPrix() > prixMax) return false;

                return true;
            })
            .collect(Collectors.toList());

        System.out.println("[RECHERCHE] " + resultats.size() + " résultat(s) :");
        resultats.forEach(p -> System.out.println("  → " + p));

        return resultats;
    }

    // ── Méthodes utilitaires exposées aux autres services ────────────────

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — modifier()                   [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Met à jour les informations d'un produit existant (prix, description, stock)
     * identifié par son ID. Seuls les champs non-null sont mis à jour.
     *
     * @param idProduit      ID du produit à modifier
     * @param nouvelleDesc   nouvelle description (null = pas de changement)
     * @param nouveauPrix    nouveau prix (≤ 0 = pas de changement)
     * @param nouveauStock   nouveau stock (< 0 = pas de changement)
     * @return Produit modifié, ou null si introuvable ou validation échouée
     */
    public Produit modifier(int idProduit, String nouvelleDesc,
                            double nouveauPrix, int nouveauStock) {

        System.out.println("\n[PRODUIT] Modification du produit #" + idProduit);

        Produit produit = trouverParId(idProduit);
        if (produit == null) {
            System.out.println("[ERREUR] Produit introuvable : #" + idProduit);
            return null;
        }

        if (!estVide(nouvelleDesc)) {
            produit.setDescription(nouvelleDesc.trim());
            System.out.println("[PRODUIT] Description mise à jour.");
        }
        if (nouveauPrix > 0) {
            produit.setPrix(nouveauPrix);
            System.out.println("[PRODUIT] Prix mis à jour : " + nouveauPrix + " MAD");
        }
        if (nouveauStock >= 0) {
            produit.setStock(nouveauStock);
            System.out.println("[PRODUIT] Stock mis à jour : " + nouveauStock);
        }

        System.out.println("[PRODUIT] Modification réussie : " + produit);
        return produit;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — supprimer()                      [👤 Oussama]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Retire un produit du catalogue en le supprimant de la base (admin uniquement).
     *
     * @param idProduit ID du produit à supprimer
     * @return true si suppression réussie, false si produit introuvable
     */
    public boolean supprimer(int idProduit) {

        System.out.println("\n[PRODUIT] Suppression du produit #" + idProduit);

        Produit produit = trouverParId(idProduit);
        if (produit == null) {
            System.out.println("[ERREUR] Produit introuvable : #" + idProduit);
            return false;
        }

        produitsDB.removeIf(p -> p.getIdProduit() == idProduit);
        System.out.println("[PRODUIT] Supprimé du catalogue : " + produit.getNom());
        return true;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — afficherDetails()            [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Retourne et affiche les détails complets d'un produit :
     * nom, prix, description et stock disponible.
     *
     * @param idProduit ID du produit
     * @return Produit trouvé, ou null s'il est introuvable
     */
    public Produit afficherDetails(int idProduit) {

        System.out.println("\n[PRODUIT] Détails du produit #" + idProduit);

        Produit p = trouverParId(idProduit);
        if (p == null) {
            System.out.println("[ERREUR] Produit introuvable : #" + idProduit);
            return null;
        }

        System.out.println("┌─────────────────────────────────────────────┐");
        System.out.printf("│  %-10s : %-32s│%n", "ID",          p.getIdProduit());
        System.out.printf("│  %-10s : %-32s│%n", "Nom",         p.getNom());
        System.out.printf("│  %-10s : %-32s│%n", "Catégorie",   p.getCategorie());
        System.out.printf("│  %-10s : %-29.2f MAD│%n", "Prix",  p.getPrix());
        System.out.printf("│  %-10s : %-32d│%n", "Stock",       p.getStock());
        System.out.printf("│  %-10s : %-32s│%n", "Dispo",       p.getStock() > 0 ? "Disponible" : "Rupture");
        System.out.println("├─────────────────────────────────────────────┤");
        System.out.printf("│  Description : %-29s│%n",
                p.getDescription() != null ? p.getDescription() : "N/A");
        System.out.println("└─────────────────────────────────────────────┘");

        return p;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — gererCategorie()             [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Associe ou modifie la catégorie d'un produit pour faciliter la navigation
     * dans le catalogue.
     *
     * @param idProduit    ID du produit
     * @param categorie    nouvelle catégorie
     * @return true si mise à jour réussie, false sinon
     */
    public boolean gererCategorie(int idProduit, String categorie) {

        System.out.println("\n[PRODUIT] Mise à jour catégorie #" + idProduit
                + " → " + categorie);

        if (estVide(categorie)) {
            System.out.println("[ERREUR] La catégorie ne peut pas être vide.");
            return false;
        }

        Produit produit = trouverParId(idProduit);
        if (produit == null) {
            System.out.println("[ERREUR] Produit introuvable : #" + idProduit);
            return false;
        }

        String ancienneCategorie = produit.getCategorie();
        produit.setCategorie(categorie.trim());
        System.out.println("[PRODUIT] Catégorie mise à jour : '"
                + ancienneCategorie + "' → '" + produit.getCategorie() + "'");
        return true;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — mettreAJourStock()               [👤 Oussama]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Met à jour automatiquement la quantité en stock d'un produit
     * après un achat validé (décrémente le stock de la quantité achetée).
     *
     * @param idProduit ID du produit
     * @param quantiteAchetee quantité à déduire du stock
     * @return true si mise à jour réussie, false si stock insuffisant ou produit introuvable
     */
    public boolean mettreAJourStock(int idProduit, int quantiteAchetee) {

        System.out.println("\n[STOCK] Mise à jour stock produit #" + idProduit
                + " (-" + quantiteAchetee + ")");

        Produit produit = trouverParId(idProduit);
        if (produit == null) {
            System.out.println("[ERREUR] Produit introuvable : #" + idProduit);
            return false;
        }
        if (quantiteAchetee <= 0) {
            System.out.println("[ERREUR] La quantité achetée doit être > 0.");
            return false;
        }
        if (produit.getStock() < quantiteAchetee) {
            System.out.println("[ERREUR] Stock insuffisant. Disponible : "
                    + produit.getStock() + " | Demandé : " + quantiteAchetee);
            return false;
        }

        int ancienStock = produit.getStock();
        produit.setStock(ancienStock - quantiteAchetee);
        System.out.println("[STOCK] Mis à jour : " + ancienStock
                + " → " + produit.getStock() + " unités");

        // Vérification automatique de rupture de stock après mise à jour
        notifierRuptureStock(produit, 3);
        return true;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — notifierRuptureStock()           [👤 Oussama]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Envoie une notification (console) lorsque le stock d'un produit atteint
     * un seuil critique ou zéro.
     *
     * @param produit    produit à surveiller
     * @param seuilAlerte seuil en dessous duquel une alerte est déclenchée
     */
    public void notifierRuptureStock(Produit produit, int seuilAlerte) {

        if (produit == null) return;

        if (produit.getStock() == 0) {
            System.out.println("⚠ [ALERTE STOCK] RUPTURE TOTALE — \""
                    + produit.getNom() + "\" est en rupture de stock !");
        } else if (produit.getStock() <= seuilAlerte) {
            System.out.println("⚠ [ALERTE STOCK] Stock critique — \""
                    + produit.getNom() + "\" : seulement "
                    + produit.getStock() + " unité(s) restante(s).");
        }
    }

    public Produit trouverParId(int id) {
        return produitsDB.stream()
                .filter(p -> p.getIdProduit() == id)
                .findFirst().orElse(null);
    }

    public List<Produit> getTous() { return new ArrayList<>(produitsDB); }

    private boolean estVide(String s) { return s == null || s.trim().isEmpty(); }
}
