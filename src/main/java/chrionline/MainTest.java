package chrionline;

import chrionline.model.*;
import chrionline.model.Commande.Statut;
import chrionline.model.Paiement.ModePaiement;
import chrionline.service.*;

import java.util.List;
import java.util.UUID;

/**
 * Classe de test — ChriOnline
 * Teste toutes les tâches codées par 👤 Amine.
 *
 * Tâches testées :
 *   ✓ Utilisateur  : inscription, deconnexion, gererSession
 *   ✓ Produit      : ajouter, consulter, rechercherProduit
 *   ✓ Panier       : ajouterProduit, calculerTotal, sauvegarderPanier, afficherRecapitulatif
 *   ✓ LignePanier  : afficherLigne
 *   ✓ Commande     : modifierStatut
 *   ✓ LigneCommande: afficherLigne
 *   ✓ Paiement     : validerPaiement, genererRecu, historiquePaiements
 */
public class MainTest {

    public static void main(String[] args) {

        UtilisateurService utilisateurService = new UtilisateurService();
        ProduitService     produitService     = new ProduitService();
        PanierService      panierService      = new PanierService();
        CommandeService    commandeService    = new CommandeService();
        PaiementService    paiementService    = new PaiementService();

        titre("TESTS PERSONNE X — CHRIONLINE");

        // ══════════════════════════════════════════════════════════════
        // 1. UTILISATEUR — inscription
        // ══════════════════════════════════════════════════════════════
        section("1. UTILISATEUR — inscription()");

        Utilisateur alice = utilisateurService.inscription(
                "Alice Martin", "alice@chrionline.ma", "Secure123!", "12 Rue Hassan II, Casablanca");
        assert alice != null : "Inscription Alice échouée";
        assert alice.getTokenSession() != null : "Session non créée après inscription";

        // Tentative en double
        utilisateurService.inscription(
                "Alice Bis", "alice@chrionline.ma", "AutrePass1", "Autre adresse");

        // Tentatives invalides
        utilisateurService.inscription("", "b@b.com", "pass1234", "addr");
        utilisateurService.inscription("Bob", "emailsansarobase", "pass1234", "addr");
        utilisateurService.inscription("Bob", "b@b.com", "court", "addr");

        // ══════════════════════════════════════════════════════════════
        // 2. UTILISATEUR — gererSession
        // ══════════════════════════════════════════════════════════════
        section("2. UTILISATEUR — gererSession()");

        String token = alice.getTokenSession();
        Utilisateur sessionUser = utilisateurService.gererSession(token);
        assert sessionUser != null : "Session valide devrait retourner l'utilisateur";

        utilisateurService.gererSession(null);
        utilisateurService.gererSession("token-bidon-invalide");

        // ══════════════════════════════════════════════════════════════
        // 3. UTILISATEUR — deconnexion
        // ══════════════════════════════════════════════════════════════
        section("3. UTILISATEUR — deconnexion()");

        boolean ok = utilisateurService.deconnexion(alice);
        assert ok : "Déconnexion aurait dû réussir";
        assert alice.getTokenSession() == null : "Token doit être null après déconnexion";

        utilisateurService.deconnexion(alice);   // déjà déconnecté

        // ══════════════════════════════════════════════════════════════
        // 4. PRODUIT — consulter
        // ══════════════════════════════════════════════════════════════
        section("4. PRODUIT — consulter()");

        List<Produit> catalogue = produitService.consulter();
        assert !catalogue.isEmpty() : "Catalogue vide";

        // ══════════════════════════════════════════════════════════════
        // 5. PRODUIT — ajouter
        // ══════════════════════════════════════════════════════════════
        section("5. PRODUIT — ajouter()");

        Produit moniteur = produitService.ajouter(
                "Moniteur 4K LG 27\"", "Écran IPS 4K 144Hz HDR", 2800.0, 5, "Informatique");
        assert moniteur != null : "Ajout moniteur échoué";

        // Doublons et erreurs
        produitService.ajouter("Moniteur 4K LG 27\"", "Doublon", 2800.0, 5, "Info");
        produitService.ajouter("", "Sans nom", 100.0, 5, "Info");
        produitService.ajouter("Test Prix", "Prix négatif", -50.0, 5, "Info");

        // ══════════════════════════════════════════════════════════════
        // 6. PRODUIT — rechercherProduit
        // ══════════════════════════════════════════════════════════════
        section("6. PRODUIT — rechercherProduit()");

        produitService.rechercherProduit("logitech", null, 0, 0);
        produitService.rechercherProduit(null, "Informatique", 0, 1000);
        produitService.rechercherProduit("moniteur", null, 0, 0);
        produitService.rechercherProduit(null, null, 500, 3000);

        // ══════════════════════════════════════════════════════════════
        // 7. PANIER — ajouterProduit + calculerTotal
        // ══════════════════════════════════════════════════════════════
        section("7. PANIER — ajouterProduit() + calculerTotal()");

        Panier panier = panierService.chargerPanier(alice.getIdUtilisateur());

        Produit souris   = produitService.trouverParId(2);
        Produit clavier  = produitService.trouverParId(3);
        Produit casque   = produitService.trouverParId(4);

        panierService.ajouterProduit(panier, souris,  2);
        panierService.ajouterProduit(panier, clavier, 1);
        panierService.ajouterProduit(panier, casque,  1);
        panierService.ajouterProduit(panier, souris,  1);  // incrémente quantité existante

        // Cas d'erreur
        panierService.ajouterProduit(null, souris, 1);
        panierService.ajouterProduit(panier, null, 1);
        panierService.ajouterProduit(panier, souris, -1);

        double total = panierService.calculerTotal(panier);
        System.out.println("\nTotal calculé = " + String.format("%.2f", total) + " MAD");

        // ══════════════════════════════════════════════════════════════
        // 8. PANIER — afficherRecapitulatif
        // ══════════════════════════════════════════════════════════════
        section("8. PANIER — afficherRecapitulatif()");

        panierService.afficherRecapitulatif(panier);
        panierService.afficherRecapitulatif(null);

        // ══════════════════════════════════════════════════════════════
        // 9. PANIER — sauvegarderPanier
        // ══════════════════════════════════════════════════════════════
        section("9. PANIER — sauvegarderPanier()");

        panierService.sauvegarderPanier(panier);

        // Vérifier que le rechargement fonctionne
        Panier rechargé = panierService.chargerPanier(alice.getIdUtilisateur());
        System.out.println("Panier rechargé : " + rechargé.getLignes().size() + " ligne(s)");

        // ══════════════════════════════════════════════════════════════
        // 10. LIGNE PANIER — afficherLigne() [Opt — 👤 Amine]
        // NOTE : calculerSousTotal() appartient à 👤 Oussama (non testé ici)
        // ══════════════════════════════════════════════════════════════
        section("10. LIGNE PANIER — afficherLigne() [Opt — Amine]");

        System.out.println("Détail de chaque ligne :");
        panier.getLignes().forEach(LignePanier::afficherLigne);

        // ══════════════════════════════════════════════════════════════
        // 11. COMMANDE — modifierStatut
        // ══════════════════════════════════════════════════════════════
        section("11. COMMANDE — modifierStatut() [facultatif]");

        // Création d'une commande factice pour le test
        String idCmd = UUID.randomUUID().toString();
        Commande commande = new Commande(idCmd, alice.getIdUtilisateur());
        commande.setMontantTotal(panier.getTotal());
        commandeService.enregistrer(commande);

        // Transitions valides
        commandeService.modifierStatut(idCmd, Statut.VALIDEE);
        commandeService.modifierStatut(idCmd, Statut.EXPEDIEE);
        commandeService.modifierStatut(idCmd, Statut.LIVREE);

        // Transitions invalides
        commandeService.modifierStatut(idCmd, Statut.ANNULEE);    // déjà LIVREE
        commandeService.modifierStatut(idCmd, Statut.VALIDEE);    // rétrogradation

        // Commande introuvable
        commandeService.modifierStatut("id-inexistant", Statut.VALIDEE);

        // ══════════════════════════════════════════════════════════════
        // 12. LIGNE COMMANDE — afficherLigne
        // ══════════════════════════════════════════════════════════════
        section("12. LIGNE COMMANDE — afficherLigne() [Opt — Amine]");

        LigneCommande lc1 = new LigneCommande(1, souris,  3);
        LigneCommande lc2 = new LigneCommande(2, clavier, 1);
        System.out.println("Lignes de commande :");
        lc1.afficherLigne();
        lc2.afficherLigne();

        // ══════════════════════════════════════════════════════════════
        // 13. PAIEMENT — validerPaiement + genererRecu + historique
        // ══════════════════════════════════════════════════════════════
        section("13. PAIEMENT — validerPaiement() + genererRecu() + historiquePaiements()");

        // Création d'un paiement factice EN_ATTENTE
        String    idCmd2    = UUID.randomUUID().toString();
        Commande  commande2 = new Commande(idCmd2, alice.getIdUtilisateur());
        commande2.setMontantTotal(1550.0);
        commandeService.enregistrer(commande2);

        String  idPaie  = UUID.randomUUID().toString();
        Paiement paie   = new Paiement(idPaie, idCmd2,
                alice.getIdUtilisateur(), ModePaiement.CARTE_BANCAIRE, 1550.0);
        paiementService.enregistrer(paie);

        // Valider
        paiementService.validerPaiement(idPaie, commandeService);

        // Re-valider (déjà traité)
        paiementService.validerPaiement(idPaie, commandeService);

        // Paiement introuvable
        paiementService.validerPaiement("id-bidon", commandeService);

        // Second paiement pour enrichir l'historique
        String idPaie2 = UUID.randomUUID().toString();
        Paiement paie2 = new Paiement(idPaie2, idCmd,
                alice.getIdUtilisateur(), ModePaiement.PAIEMENT_FICTIF, 2350.0);
        paiementService.enregistrer(paie2);
        paiementService.validerPaiement(idPaie2, commandeService);

        // Historique
        paiementService.historiquePaiements(alice.getIdUtilisateur());
        paiementService.historiquePaiements(999);  // utilisateur sans paiements

        // ══════════════════════════════════════════════════════════════
        titre("TOUS LES TESTS PERSONNE X : TERMINÉS ✓");
    }

    // ── Helpers d'affichage ──────────────────────────────────────────────

    private static void titre(String t) {
        System.out.println("\n" + "█".repeat(65));
        System.out.println("  " + t);
        System.out.println("█".repeat(65));
    }

    private static void section(String s) {
        System.out.println("\n" + "▶ ".repeat(3) + s);
        System.out.println("─".repeat(55));
    }
}
