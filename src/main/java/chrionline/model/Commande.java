package chrionline.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entité Commande — ChriOnline
 */
public class Commande {

    public enum Statut {
        EN_ATTENTE, VALIDEE, EXPEDIEE, LIVREE, ANNULEE
    }

    private String               idCommande;
    private int                  idUtilisateur;
    private List<LigneCommande>  lignes;
    private Statut               statut;
    private double               montantTotal;
    private LocalDateTime        dateCommande;

    public Commande() {
        this.lignes      = new ArrayList<>();
        this.statut      = Statut.EN_ATTENTE;
        this.dateCommande = LocalDateTime.now();
    }

    public Commande(String idCommande, int idUtilisateur) {
        this();
        this.idCommande    = idCommande;
        this.idUtilisateur = idUtilisateur;
    }

    public String              getIdCommande()          { return idCommande; }
    public void                setIdCommande(String id) { this.idCommande = id; }
    public int                 getIdUtilisateur()       { return idUtilisateur; }
    public void                setIdUtilisateur(int id) { this.idUtilisateur = id; }
    public List<LigneCommande> getLignes()              { return lignes; }
    public void                setLignes(List<LigneCommande> l) { this.lignes = l; }
    public Statut              getStatut()              { return statut; }
    public void                setStatut(Statut s)      { this.statut = s; }
    public double              getMontantTotal()        { return montantTotal; }
    public void                setMontantTotal(double m){ this.montantTotal = m; }
    public LocalDateTime       getDateCommande()        { return dateCommande; }
    public void                setDateCommande(LocalDateTime d) { this.dateCommande = d; }

    @Override
    public String toString() {
        return "Commande{id='" + idCommande + '\''
                + ", statut=" + statut
                + ", montant=" + montantTotal + '}';
    }
}
