package chrionline.model;

import java.time.LocalDateTime;

/**
 * Entité Paiement — ChriOnline
 */
public class Paiement {

    public enum StatutPaiement { EN_ATTENTE, ACCEPTE, REFUSE, REMBOURSE }
    public enum ModePaiement   { CARTE_BANCAIRE, PAIEMENT_FICTIF }

    private String          idPaiement;
    private String          idCommande;
    private int             idUtilisateur;
    private ModePaiement    modePaiement;
    private double          montant;
    private StatutPaiement  statutPaiement;
    private LocalDateTime   datePaiement;

    public Paiement() {
        this.statutPaiement = StatutPaiement.EN_ATTENTE;
        this.datePaiement   = LocalDateTime.now();
    }

    public Paiement(String idPaiement, String idCommande, int idUtilisateur,
                    ModePaiement mode, double montant) {
        this();
        this.idPaiement    = idPaiement;
        this.idCommande    = idCommande;
        this.idUtilisateur = idUtilisateur;
        this.modePaiement  = mode;
        this.montant       = montant;
    }

    public String         getIdPaiement()              { return idPaiement; }
    public void           setIdPaiement(String id)     { this.idPaiement = id; }
    public String         getIdCommande()              { return idCommande; }
    public void           setIdCommande(String id)     { this.idCommande = id; }
    public int            getIdUtilisateur()           { return idUtilisateur; }
    public void           setIdUtilisateur(int id)     { this.idUtilisateur = id; }
    public ModePaiement   getModePaiement()            { return modePaiement; }
    public void           setModePaiement(ModePaiement m) { this.modePaiement = m; }
    public double         getMontant()                 { return montant; }
    public void           setMontant(double m)         { this.montant = m; }
    public StatutPaiement getStatutPaiement()          { return statutPaiement; }
    public void           setStatutPaiement(StatutPaiement s) { this.statutPaiement = s; }
    public LocalDateTime  getDatePaiement()            { return datePaiement; }
    public void           setDatePaiement(LocalDateTime d)    { this.datePaiement = d; }

    @Override
    public String toString() {
        return "Paiement{id='" + idPaiement + '\''
                + ", commande='" + idCommande + '\''
                + ", montant=" + montant
                + ", statut=" + statutPaiement + '}';
    }
}
