package chrionline.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entité Panier — ChriOnline
 */
public class Panier {

    private int              idPanier;
    private int              idUtilisateur;
    private List<LignePanier> lignes;
    private double           total;
    private LocalDateTime    dateCreation;

    public Panier() {
        this.lignes      = new ArrayList<>();
        this.total       = 0.0;
        this.dateCreation = LocalDateTime.now();
    }

    public Panier(int idPanier, int idUtilisateur) {
        this();
        this.idPanier       = idPanier;
        this.idUtilisateur  = idUtilisateur;
    }

    public int              getIdPanier()          { return idPanier; }
    public void             setIdPanier(int id)    { this.idPanier = id; }
    public int              getIdUtilisateur()     { return idUtilisateur; }
    public void             setIdUtilisateur(int id) { this.idUtilisateur = id; }
    public List<LignePanier> getLignes()           { return lignes; }
    public void             setLignes(List<LignePanier> l) { this.lignes = l; }
    public double           getTotal()             { return total; }
    public void             setTotal(double t)     { this.total = t; }
    public LocalDateTime    getDateCreation()      { return dateCreation; }
    public void             setDateCreation(LocalDateTime d) { this.dateCreation = d; }

    @Override
    public String toString() {
        return "Panier{id=" + idPanier + ", lignes=" + lignes.size()
                + ", total=" + total + '}';
    }
}
