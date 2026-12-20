package chrionline.dao;

import chrionline.db.JsonDB;
import chrionline.model.Paiement;
import java.util.*;
import java.util.stream.Collectors;

/**
 * DAO Paiement — JsonDB cross-platform
 * Colonnes: 0=id(UUID), 1=id_commande, 2=id_utilisateur, 3=mode, 4=montant, 5=statut
 */
public class PaiementDAO {

    private static final String T = "paiements";

    public void inserer(Paiement p) {
        JsonDB.insererAvecId(T, new String[]{
            JsonDB.esc(p.getIdPaiement()),
            JsonDB.esc(p.getIdCommande()),
            String.valueOf(p.getIdUtilisateur()),
            p.getModePaiement().name(),
            String.valueOf(p.getMontant()),
            p.getStatutPaiement().name()
        });
    }

    public void mettreAJourStatut(String id, String statut) {
        JsonDB.mettreAJour(T, id, 5, statut);
        JsonDB.viderCache(T);
    }

    public Paiement trouverParId(String id) {
        String[] r = JsonDB.trouverParId(T, id);
        return r == null ? null : mapper(r);
    }

    public List<Paiement> listerParUtilisateur(int idUtilisateur) {
        return JsonDB.lire(T).stream()
            .filter(r -> r.length > 2 && r[2].trim().equals(String.valueOf(idUtilisateur)))
            .map(this::mapper)
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }

    private Paiement mapper(String[] r) {
        if (r == null || r.length < 6) return null;
        try {
            Paiement p = new Paiement();
            p.setIdPaiement(r[0].trim());
            p.setIdCommande(r[1].trim());
            p.setIdUtilisateur(Integer.parseInt(r[2].trim()));
            p.setModePaiement(Paiement.ModePaiement.valueOf(r[3].trim()));
            p.setMontant(Double.parseDouble(r[4].trim()));
            p.setStatutPaiement(Paiement.StatutPaiement.valueOf(r[5].trim()));
            return p;
        } catch (Exception e) { return null; }
    }
}
