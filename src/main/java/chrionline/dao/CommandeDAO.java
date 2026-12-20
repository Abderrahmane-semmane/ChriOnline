package chrionline.dao;

import chrionline.db.JsonDB;
import chrionline.model.Commande;
import java.util.*;
import java.util.stream.Collectors;

/**
 * DAO Commande — JsonDB cross-platform
 * Colonnes: 0=id(UUID), 1=id_utilisateur, 2=statut, 3=montant_total
 */
public class CommandeDAO {

    private static final String T = "commandes";

    public void inserer(Commande c) {
        JsonDB.insererAvecId(T, new String[]{
            JsonDB.esc(c.getIdCommande()),
            String.valueOf(c.getIdUtilisateur()),
            c.getStatut().name(),
            String.valueOf(c.getMontantTotal())
        });
    }

    public void mettreAJourStatut(String id, String statut) {
        JsonDB.mettreAJour(T, id, 2, statut);
        JsonDB.viderCache(T);
    }

    public Commande trouverParId(String id) {
        String[] r = JsonDB.trouverParId(T, id);
        return r == null ? null : mapper(r);
    }

    public List<Commande> listerParUtilisateur(int idUtilisateur) {
        return JsonDB.lire(T).stream()
            .filter(r -> r.length > 1 && r[1].trim().equals(String.valueOf(idUtilisateur)))
            .map(this::mapper)
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }

    public List<Commande> listerToutes() {
        return JsonDB.lire(T).stream().map(this::mapper).filter(Objects::nonNull).collect(Collectors.toList());
    }

    private Commande mapper(String[] r) {
        if (r == null || r.length < 4) return null;
        try {
            Commande c = new Commande();
            c.setIdCommande(r[0].trim());
            c.setIdUtilisateur(Integer.parseInt(r[1].trim()));
            c.setStatut(Commande.Statut.valueOf(r[2].trim()));
            c.setMontantTotal(Double.parseDouble(r[3].trim()));
            return c;
        } catch (Exception e) { return null; }
    }
}
