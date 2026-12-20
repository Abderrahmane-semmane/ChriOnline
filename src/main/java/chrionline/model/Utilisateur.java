package chrionline.model;

import java.time.LocalDateTime;

/**
 * Entité Utilisateur — ChriOnline
 * Représente un compte client ou administrateur.
 */
public class Utilisateur {

    private int    idUtilisateur;
    private String nom;
    private String email;
    private String motDePasse;   // stocké hashé (SHA-256)
    private String adresse;
    private String role;         // "client" | "admin"
    private String tokenSession; // null si déconnecté
    private LocalDateTime dateCreation;

    // ── Constructeurs ────────────────────────────────────────────────────

    public Utilisateur() {}

    public Utilisateur(int idUtilisateur, String nom, String email,
                       String motDePasse, String adresse, String role) {
        this.idUtilisateur = idUtilisateur;
        this.nom           = nom;
        this.email         = email;
        this.motDePasse    = motDePasse;
        this.adresse       = adresse;
        this.role          = role;
        this.dateCreation  = LocalDateTime.now();
    }

    // ── Getters / Setters ────────────────────────────────────────────────

    public int    getIdUtilisateur()           { return idUtilisateur; }
    public void   setIdUtilisateur(int id)     { this.idUtilisateur = id; }
    public String getNom()                     { return nom; }
    public void   setNom(String nom)           { this.nom = nom; }
    public String getEmail()                   { return email; }
    public void   setEmail(String email)       { this.email = email; }
    public String getMotDePasse()              { return motDePasse; }
    public void   setMotDePasse(String mdp)    { this.motDePasse = mdp; }
    public String getAdresse()                 { return adresse; }
    public void   setAdresse(String adresse)   { this.adresse = adresse; }
    public String getRole()                    { return role; }
    public void   setRole(String role)         { this.role = role; }
    public String getTokenSession()            { return tokenSession; }
    public void   setTokenSession(String t)    { this.tokenSession = t; }
    public LocalDateTime getDateCreation()     { return dateCreation; }
    public void   setDateCreation(LocalDateTime d) { this.dateCreation = d; }

    @Override
    public String toString() {
        return "Utilisateur{id=" + idUtilisateur
                + ", nom='" + nom + '\''
                + ", email='" + email + '\''
                + ", role='" + role + '\''
                + '}';
    }
}
