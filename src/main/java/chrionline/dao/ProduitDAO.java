package chrionline.dao;

import chrionline.db.JsonDB;
import chrionline.model.Produit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * DAO Produit — JsonDB cross-platform
 * Colonnes: 0=id, 1=nom, 2=description, 3=prix, 4=stock, 5=categorie
 */
public class ProduitDAO {

    private static final String T = "produits";

    public int inserer(Produit p) {
        return JsonDB.inserer(T, new String[]{
            JsonDB.esc(p.getNom()), JsonDB.esc(p.getDescription()),
            String.valueOf(p.getPrix()), String.valueOf(p.getStock()),
            JsonDB.esc(p.getCategorie())
        });
    }

    public Produit trouverParId(int id) {
        String[] r = JsonDB.trouverParId(T, String.valueOf(id));
        return r == null ? null : mapper(r);
    }

    public List<Produit> listerDisponibles() {
        return JsonDB.lire(T).stream()
            .filter(r -> r.length > 4 && parseIntSafe(r[4]) > 0)
            .map(this::mapper)
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }

    public List<Produit> rechercher(String motCle, String categorie, double prixMin, double prixMax) {
        return JsonDB.lire(T).stream()
            .filter(r -> r.length > 4 && parseIntSafe(r[4]) > 0)
            .filter(r -> {
                if (motCle != null && !motCle.isBlank()) {
                    String kw = motCle.toLowerCase();
                    boolean m = (r.length > 1 && r[1].toLowerCase().contains(kw))
                             || (r.length > 2 && r[2].toLowerCase().contains(kw));
                    if (!m) return false;
                }
                if (categorie != null && !categorie.isBlank()) {
                    if (r.length <= 5 || !r[5].equalsIgnoreCase(categorie)) return false;
                }
                double prix = r.length > 3 ? parseDoubleSafe(r[3]) : 0;
                if (prixMin > 0 && prix < prixMin) return false;
                if (prixMax > 0 && prix > prixMax) return false;
                return true;
            })
            .map(this::mapper)
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }

    public void mettreAJourStock(int id, int qte) {
        JsonDB.mettreAJour(T, String.valueOf(id), 4, String.valueOf(qte));
        JsonDB.viderCache(T);
    }

    private Produit mapper(String[] r) {
        if (r == null || r.length < 5) return null;
        try {
            return new Produit(
                Integer.parseInt(r[0].trim()),
                r[1].trim(), r[2].trim(),
                parseDoubleSafe(r[3]),
                parseIntSafe(r[4]),
                r.length > 5 ? r[5].trim() : "General"
            );
        } catch (Exception e) { return null; }
    }

    private int    parseIntSafe(String s)    { try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; } }
    private double parseDoubleSafe(String s) { try { return Double.parseDouble(s.trim()); } catch (Exception e) { return 0; } }
}
