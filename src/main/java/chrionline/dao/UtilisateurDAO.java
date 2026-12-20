package chrionline.dao;

import chrionline.db.JsonDB;
import chrionline.model.Utilisateur;
import chrionline.util.PasswordUtil;
import java.util.*;

/**
 * DAO Utilisateur — JsonDB cross-platform
 * Colonnes: 0=id, 1=nom, 2=email, 3=mot_de_passe, 4=adresse, 5=role
 */
public class UtilisateurDAO {

    private static final String T = "utilisateurs";

    public int inserer(Utilisateur u) {
        // Vérifier unicité email
        if (trouverParEmail(u.getEmail()) != null) return -1;
        return JsonDB.inserer(T, new String[]{
            JsonDB.esc(u.getNom()), JsonDB.esc(u.getEmail()),
            JsonDB.esc(u.getMotDePasse()), JsonDB.esc(u.getAdresse()),
            JsonDB.esc(u.getRole())
        });
    }

    public Utilisateur trouverParEmail(String email) {
        List<String[]> rows = JsonDB.rechercher(T, 2, email);
        return rows.isEmpty() ? null : mapper(rows.get(0));
    }

    public Utilisateur trouverParId(int id) {
        String[] r = JsonDB.trouverParId(T, String.valueOf(id));
        return r == null ? null : mapper(r);
    }

    public List<Utilisateur> listerTous() {
        List<Utilisateur> liste = new ArrayList<>();
        JsonDB.lire(T).forEach(r -> liste.add(mapper(r)));
        return liste;
    }

    public Utilisateur authentifier(String email, String mdpBrut) {
        Utilisateur u = trouverParEmail(email);
        return (u != null && PasswordUtil.verifier(mdpBrut, u.getMotDePasse())) ? u : null;
    }

    private Utilisateur mapper(String[] r) {
        if (r == null || r.length < 3) return null;
        Utilisateur u = new Utilisateur();
        try { u.setIdUtilisateur(Integer.parseInt(r[0].trim())); } catch (Exception ignored) {}
        u.setNom(r.length > 1 ? r[1].trim() : "");
        u.setEmail(r.length > 2 ? r[2].trim() : "");
        u.setMotDePasse(r.length > 3 ? r[3].trim() : "");
        u.setAdresse(r.length > 4 ? r[4].trim() : "");
        u.setRole(r.length > 5 ? r[5].trim() : "client");
        return u;
    }
}
