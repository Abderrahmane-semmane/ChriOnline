package chrionline.service;

import chrionline.model.Commande;
import chrionline.model.LigneCommande;
import chrionline.model.Paiement;
import chrionline.model.Paiement.StatutPaiement;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service Paiement — ChriOnline
 *
 * ╔══════════════════════════════════════════════════════╗
 * ║  Tâches 👤 Amine                                   ║
 * ║  • validerPaiement()      1.5h  [obligatoire]        ║
 * ║  • genererRecu()          0.5h  [obligatoire]        ║
 * ║  • historiquePaiements()  1.0h  [facultatif]         ║
 * ╚══════════════════════════════════════════════════════╝
 */
public class PaiementService {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    // ── DAO simulé ───────────────────────────────────────────────────────
    private final Map<String, Paiement> paiementsDB = new HashMap<>();

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — validerPaiement()                [👤 Amine]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Vérifie et confirme une transaction de paiement simulée.
     *
     * Étapes de validation :
     *   1. Paiement existant et non déjà traité
     *   2. Montant cohérent (> 0)
     *   3. Simulation de la réponse bancaire (toujours ACCEPTE en démo)
     *   4. Mise à jour du statut du paiement → ACCEPTE
     *   5. Mise à jour du statut de la commande associée → VALIDEE
     *
     * @param idPaiement       identifiant du paiement à valider
     * @param commandeService  service commande pour mise à jour du statut
     * @return true si validation réussie, false sinon
     */
    public boolean validerPaiement(String idPaiement, CommandeService commandeService) {

        System.out.println("\n[PAIEMENT] Validation du paiement : " + idPaiement);

        // ── 1. Recherche du paiement ─────────────────────────────────────
        Paiement paiement = paiementsDB.get(idPaiement);
        if (paiement == null) {
            System.out.println("[ERREUR] Paiement introuvable : " + idPaiement);
            return false;
        }

        // ── 2. Vérification : non déjà traité ────────────────────────────
        if (paiement.getStatutPaiement() != StatutPaiement.EN_ATTENTE) {
            System.out.println("[ERREUR] Paiement déjà traité. Statut actuel : "
                    + paiement.getStatutPaiement());
            return false;
        }

        // ── 3. Vérification du montant ───────────────────────────────────
        if (paiement.getMontant() <= 0) {
            System.out.println("[ERREUR] Montant invalide : " + paiement.getMontant());
            paiement.setStatutPaiement(StatutPaiement.REFUSE);
            return false;
        }

        // ── 4. Simulation de la réponse bancaire ─────────────────────────
        boolean reponseBancaire = simulerReponseBancaire(paiement);
        System.out.println("[BANQUE] Réponse simulée : "
                + (reponseBancaire ? "ACCEPTÉ ✓" : "REFUSÉ ✗"));

        if (!reponseBancaire) {
            paiement.setStatutPaiement(StatutPaiement.REFUSE);
            System.out.println("[PAIEMENT] Paiement refusé.");
            return false;
        }

        // ── 5. Validation finale ─────────────────────────────────────────
        paiement.setStatutPaiement(StatutPaiement.ACCEPTE);
        System.out.println("[PAIEMENT] Validé avec succès — "
                + String.format("%.2f", paiement.getMontant()) + " MAD");

        // Mise à jour commande → VALIDEE
        if (commandeService != null && paiement.getIdCommande() != null) {
            commandeService.modifierStatut(paiement.getIdCommande(),
                    Commande.Statut.VALIDEE);
        }

        // Génération automatique du reçu
        genererRecu(paiement);
        return true;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — genererRecu()                    [👤 Amine]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Génère et affiche un reçu de paiement formaté.
     *
     * Le reçu contient :
     *   - Numéro du reçu (= ID paiement)
     *   - ID commande associée
     *   - Mode de paiement
     *   - Montant payé
     *   - Date et heure de la transaction
     *   - Statut final
     *
     * @param paiement paiement dont on génère le reçu
     */
    public void genererRecu(Paiement paiement) {

        if (paiement == null) {
            System.out.println("[ERREUR] Impossible de générer un reçu pour un paiement null.");
            return;
        }

        System.out.println("\n" + "═".repeat(55));
        System.out.println("         REÇU DE PAIEMENT — CHRIONLINE");
        System.out.println("═".repeat(55));
        System.out.printf("  %-22s : %s%n", "N° Reçu",       paiement.getIdPaiement());
        System.out.printf("  %-22s : %s%n", "N° Commande",   paiement.getIdCommande());
        System.out.printf("  %-22s : %s%n", "Client #",      paiement.getIdUtilisateur());
        System.out.printf("  %-22s : %s%n", "Mode paiement", paiement.getModePaiement());
        System.out.printf("  %-22s : %.2f MAD%n", "Montant payé", paiement.getMontant());
        System.out.printf("  %-22s : %s%n", "Date transaction",
                paiement.getDatePaiement().format(FMT));
        System.out.printf("  %-22s : %s%n", "Statut",        paiement.getStatutPaiement());
        System.out.println("─".repeat(55));
        if (paiement.getStatutPaiement() == StatutPaiement.ACCEPTE) {
            System.out.println("  ✓ Paiement accepté — Merci pour votre achat !");
        } else {
            System.out.println("  ✗ Paiement " + paiement.getStatutPaiement());
        }
        System.out.println("═".repeat(55));
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — historiquePaiements()            [👤 Amine]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Retourne et affiche l'historique complet des paiements d'un utilisateur,
     * triés par date décroissante (plus récent en premier).
     *
     * @param idUtilisateur identifiant de l'utilisateur
     * @return liste des paiements de l'utilisateur (peut être vide)
     */
    public List<Paiement> historiquePaiements(int idUtilisateur) {

        System.out.println("\n[HISTORIQUE] Paiements de l'utilisateur #" + idUtilisateur);

        List<Paiement> historique = paiementsDB.values().stream()
                .filter(p -> p.getIdUtilisateur() == idUtilisateur)
                .sorted((a, b) -> b.getDatePaiement().compareTo(a.getDatePaiement()))
                .collect(Collectors.toList());

        if (historique.isEmpty()) {
            System.out.println("  Aucun paiement trouvé pour cet utilisateur.");
            return historique;
        }

        System.out.println("─".repeat(75));
        System.out.printf("  %-36s %-12s %-10s %-12s %s%n",
                "ID Paiement", "Commande", "Montant", "Statut", "Date");
        System.out.println("─".repeat(75));

        for (Paiement p : historique) {
            System.out.printf("  %-36s %-12s %10.2f %-12s %s%n",
                    p.getIdPaiement(),
                    p.getIdCommande() != null ? p.getIdCommande().substring(0, 8) + "..." : "N/A",
                    p.getMontant(),
                    p.getStatutPaiement(),
                    p.getDatePaiement().format(FMT));
        }

        System.out.println("─".repeat(75));
        double totalPaye = historique.stream()
                .filter(p -> p.getStatutPaiement() == StatutPaiement.ACCEPTE)
                .mapToDouble(Paiement::getMontant).sum();
        System.out.printf("  Total payé (acceptés) : %.2f MAD | %d transaction(s)%n",
                totalPaye, historique.size());
        System.out.println("─".repeat(75));

        return historique;
    }

    // ── Méthodes support ─────────────────────────────────────────────────

    // ── Méthodes support ─────────────────────────────────────────────────

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — initierPaiement()            [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Démarre le processus de paiement pour une commande en initialisant
     * les paramètres de transaction et en créant un objet Paiement EN_ATTENTE.
     *
     * @param idCommande     identifiant de la commande à payer
     * @param idUtilisateur  identifiant de l'utilisateur
     * @param mode           mode de paiement choisi
     * @param montant        montant à payer
     * @return Paiement créé en statut EN_ATTENTE, ou null si paramètres invalides
     */
    public Paiement initierPaiement(String idCommande, int idUtilisateur,
                                    Paiement.ModePaiement mode, double montant) {

        System.out.println("\n[PAIEMENT] Initiation pour commande : " + idCommande);

        if (idCommande == null || idCommande.isBlank()) {
            System.out.println("[ERREUR] ID commande invalide.");
            return null;
        }
        if (montant <= 0) {
            System.out.println("[ERREUR] Montant invalide : " + montant);
            return null;
        }
        if (mode == null) {
            System.out.println("[ERREUR] Mode de paiement non spécifié.");
            return null;
        }

        String idPaiement = java.util.UUID.randomUUID().toString();
        Paiement paiement = new Paiement(idPaiement, idCommande,
                                          idUtilisateur, mode, montant);
        enregistrer(paiement);

        System.out.println("[PAIEMENT] Initié avec succès : " + paiement);
        System.out.printf("[PAIEMENT] Montant : %.2f MAD | Mode : %s%n",
                montant, mode);
        return paiement;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE OBLIGATOIRE — simulerCarte()                   [👤 Oussama]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Simule un paiement par carte bancaire en générant une réponse fictive
     * d'acceptation ou de refus basée sur des règles déterministes.
     *
     * Règles de simulation :
     *   - Montant ≤ 0           → REFUSE  (montant invalide)
     *   - Montant > 50 000 MAD  → REFUSE  (plafond dépassé)
     *   - Numéro de carte vide  → REFUSE  (données manquantes)
     *   - Numéro commence par "0000" → REFUSE (carte bloquée simulée)
     *   - Sinon                 → ACCEPTE
     *
     * @param numeroCarte  numéro de carte bancaire (simulé, non vérifié)
     * @param montant      montant à débiter
     * @return true si la transaction est acceptée, false si refusée
     */
    public boolean simulerCarte(String numeroCarte, double montant) {

        System.out.println("\n[CARTE] Simulation paiement carte — Montant : "
                + String.format("%.2f", montant) + " MAD");

        if (montant <= 0) {
            System.out.println("[CARTE] ✗ REFUSÉ — Montant invalide.");
            return false;
        }
        if (montant > 50_000.0) {
            System.out.println("[CARTE] ✗ REFUSÉ — Plafond de 50 000 MAD dépassé.");
            return false;
        }
        if (numeroCarte == null || numeroCarte.trim().isEmpty()) {
            System.out.println("[CARTE] ✗ REFUSÉ — Numéro de carte manquant.");
            return false;
        }
        if (numeroCarte.trim().startsWith("0000")) {
            System.out.println("[CARTE] ✗ REFUSÉ — Carte bloquée (simulation).");
            return false;
        }

        System.out.println("[CARTE] ✓ ACCEPTÉ — Transaction de "
                + String.format("%.2f", montant) + " MAD autorisée.");
        return true;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — rembourserPaiement()         [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Initie un remboursement simulé suite à une annulation de commande
     * et met à jour le statut du paiement → REMBOURSE.
     *
     * @param idPaiement identifiant du paiement à rembourser
     * @return true si remboursement effectué, false sinon
     */
    public boolean rembourserPaiement(String idPaiement) {

        System.out.println("\n[REMBOURSEMENT] Demande pour paiement : " + idPaiement);

        Paiement paiement = trouverParId(idPaiement);
        if (paiement == null) {
            System.out.println("[ERREUR] Paiement introuvable : " + idPaiement);
            return false;
        }

        if (paiement.getStatutPaiement() != Paiement.StatutPaiement.ACCEPTE) {
            System.out.println("[ERREUR] Seuls les paiements ACCEPTÉS peuvent être remboursés. "
                    + "Statut actuel : " + paiement.getStatutPaiement());
            return false;
        }

        paiement.setStatutPaiement(Paiement.StatutPaiement.REMBOURSE);
        System.out.printf("[REMBOURSEMENT] ✓ Remboursement de %.2f MAD effectué "
                + "pour la commande '%s'.%n",
                paiement.getMontant(), paiement.getIdCommande());
        return true;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — verifierSecurite()           [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Effectue des vérifications de sécurité sur les données de paiement
     * avant de valider la transaction.
     *
     * Vérifications :
     *   1. Paiement existant et en statut EN_ATTENTE
     *   2. Montant positif et inférieur au plafond (50 000 MAD)
     *   3. Commande et utilisateur associés non nuls
     *   4. Mode de paiement défini
     *
     * @param idPaiement identifiant du paiement à vérifier
     * @return true si toutes les vérifications sont passées, false sinon
     */
    public boolean verifierSecurite(String idPaiement) {

        System.out.println("\n[SECURITE] Vérification du paiement : " + idPaiement);

        Paiement paiement = trouverParId(idPaiement);
        if (paiement == null) {
            System.out.println("[SECURITE] ✗ Paiement introuvable.");
            return false;
        }

        boolean ok = true;

        // Vérification 1 : statut
        if (paiement.getStatutPaiement() != Paiement.StatutPaiement.EN_ATTENTE) {
            System.out.println("[SECURITE] ✗ Statut inattendu : "
                    + paiement.getStatutPaiement());
            ok = false;
        }

        // Vérification 2 : montant
        if (paiement.getMontant() <= 0 || paiement.getMontant() > 50_000.0) {
            System.out.println("[SECURITE] ✗ Montant hors limites : "
                    + paiement.getMontant() + " MAD");
            ok = false;
        }

        // Vérification 3 : commande et utilisateur
        if (paiement.getIdCommande() == null || paiement.getIdCommande().isBlank()) {
            System.out.println("[SECURITE] ✗ ID commande manquant.");
            ok = false;
        }
        if (paiement.getIdUtilisateur() <= 0) {
            System.out.println("[SECURITE] ✗ ID utilisateur invalide.");
            ok = false;
        }

        // Vérification 4 : mode de paiement
        if (paiement.getModePaiement() == null) {
            System.out.println("[SECURITE] ✗ Mode de paiement non défini.");
            ok = false;
        }

        if (ok) {
            System.out.println("[SECURITE] ✓ Toutes les vérifications de sécurité sont passées.");
        } else {
            System.out.println("[SECURITE] ✗ Vérification de sécurité échouée — paiement bloqué.");
        }

        return ok;
    }

    // ════════════════════════════════════════════════════════════════════
    // MÉTHODE FACULTATIVE — choisirModePaiement()        [👤 Abderrahmane]
    // ════════════════════════════════════════════════════════════════════

    /**
     * Permet à l'utilisateur de sélectionner son mode de paiement
     * (carte bancaire ou paiement fictif) et met à jour le paiement en cours.
     *
     * @param idPaiement    identifiant du paiement à mettre à jour
     * @param modePaiement  mode de paiement choisi par l'utilisateur
     * @return Paiement mis à jour, ou null si introuvable
     */
    public Paiement choisirModePaiement(String idPaiement,
                                        Paiement.ModePaiement modePaiement) {

        System.out.println("\n[PAIEMENT] Choix du mode de paiement : " + modePaiement);

        if (modePaiement == null) {
            System.out.println("[ERREUR] Mode de paiement non spécifié.");
            return null;
        }

        Paiement paiement = trouverParId(idPaiement);
        if (paiement == null) {
            System.out.println("[ERREUR] Paiement introuvable : " + idPaiement);
            return null;
        }

        if (paiement.getStatutPaiement() != Paiement.StatutPaiement.EN_ATTENTE) {
            System.out.println("[ERREUR] Le mode ne peut être changé que pour un paiement EN_ATTENTE.");
            return null;
        }

        paiement.setModePaiement(modePaiement);
        System.out.println("[PAIEMENT] Mode de paiement sélectionné : " + modePaiement);
        return paiement;
    }

    /**
     * Enregistre un paiement dans le DAO (appelé par 👤 Abderrahmane via initierPaiement).
     */
    public void enregistrer(Paiement paiement) {
        if (paiement != null) {
            paiementsDB.put(paiement.getIdPaiement(), paiement);
        }
    }

    public Paiement trouverParId(String id) { return paiementsDB.get(id); }

    public List<Paiement> getTous() { return new ArrayList<>(paiementsDB.values()); }

    /**
     * Simulation de réponse bancaire.
     * En production : appel à une API de paiement réelle.
     * Ici : ACCEPTE si montant raisonnable (≤ 50 000 MAD), REFUSE sinon.
     */
    private boolean simulerReponseBancaire(Paiement paiement) {
        return paiement.getMontant() > 0 && paiement.getMontant() <= 50_000.0;
    }
}
