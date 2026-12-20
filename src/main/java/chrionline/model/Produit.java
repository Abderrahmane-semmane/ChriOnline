package chrionline.model;

/**
 * Entité Produit — ChriOnline
 */
public class Produit {

    private int    idProduit;
    private String nom;
    private String description;
    private double prix;
    private int    stock;
    private String categorie;

    public Produit() {}

    public Produit(int idProduit, String nom, String description,
                   double prix, int stock, String categorie) {
        this.idProduit   = idProduit;
        this.nom         = nom;
        this.description = description;
        this.prix        = prix;
        this.stock       = stock;
        this.categorie   = categorie;
    }

    public int    getIdProduit()               { return idProduit; }
    public void   setIdProduit(int id)         { this.idProduit = id; }
    public String getNom()                     { return nom; }
    public void   setNom(String nom)           { this.nom = nom; }
    public String getDescription()             { return description; }
    public void   setDescription(String d)     { this.description = d; }
    public double getPrix()                    { return prix; }
    public void   setPrix(double prix)         { this.prix = prix; }
    public int    getStock()                   { return stock; }
    public void   setStock(int stock)          { this.stock = stock; }
    public String getCategorie()               { return categorie; }
    public void   setCategorie(String c)       { this.categorie = c; }

    @Override
    public String toString() {
        return "Produit{id=" + idProduit
                + ", nom='" + nom + '\''
                + ", prix=" + prix
                + ", stock=" + stock + '}';
    }
}
