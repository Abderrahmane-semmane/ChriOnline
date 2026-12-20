package chrionline.gui;

import chrionline.service.SimulateurPaiementChiffre.ClePublique;
import chrionline.service.SimulateurPaiementChiffre.ResultatPaiement;

import javax.swing.*;
import java.awt.*;

final class SuiviPaiementFormulaire extends JPanel {
    private static final Color VERT = new Color(0x1D633D);
    private static final Color ROUGE = new Color(0x9C3137);
    private final CarteResultat carte = new CarteResultat();
    private final JLabel ecoute = new JLabel("L’observateur a copié les données chiffrées. Ses clés ont échoué.");

    SuiviPaiementFormulaire() {
        super(new BorderLayout(0, 6));
        setOpaque(false);
        JLabel titre = new JLabel("Suivi du paiement");
        titre.setFont(AppTheme.F_BTN);
        titre.setForeground(AppTheme.SECONDARY);
        add(titre, BorderLayout.NORTH);

        add(carte, BorderLayout.CENTER);
        ecoute.setFont(AppTheme.F_SMALL);
        ecoute.setVisible(false);
        add(ecoute, BorderLayout.SOUTH);
        setVisible(false);
    }

    void commencer(boolean fauxServeur) {
        carte.choisirMode(fauxServeur);
        carte.afficher("Vérification en cours", "ChriOnline attend la réponse signée.", null, AppTheme.SECONDARY);
        ecoute.setVisible(false);
        setVisible(true);
        revalidate();
    }

    void terminer(boolean fauxServeur, ResultatPaiement resultat, boolean observateur) {
        String etat;
        String explication;
        Color couleur;
        switch (resultat.decision()) {
            case ACCEPTE -> {
                etat = "Paiement accepté";
                explication = "Le serveur de confiance a signé la réponse. La vérification réussit : ChriOnline "
                        + "déchiffre la réponse et accepte le paiement fictif.";
                couleur = VERT;
            }
            case SIGNATURE_REJETEE -> {
                etat = "Signature rejetée";
                explication = fauxServeur
                        ? "Le faux serveur a signé avec une autre clé. La vérification échoue : ChriOnline "
                                + "écarte la réponse avant de la déchiffrer. Aucune commande n’est créée."
                        : "La clé attendue ne valide pas la signature. ChriOnline rejette la réponse.";
                couleur = ROUGE;
            }
            case REFUSE -> {
                etat = "Paiement refusé";
                explication = "La signature est valide. Le serveur a refusé le paiement.";
                couleur = ROUGE;
            }
            default -> throw new IllegalStateException("Résultat inconnu.");
        }
        carte.afficher(etat, explication, resultat, couleur);
        ecoute.setVisible(observateur);
        revalidate();
    }

    void interrompre() {
        String explication = "La vérification de la réponse n’a pas abouti. Tu peux réessayer.";
        carte.afficher("Vérification interrompue", explication, null, ROUGE);
    }

    private static final class CarteResultat extends JPanel {
        private final JLabel nom = new JLabel();
        private final JLabel etat = new JLabel();
        private final JLabel cleAttendue = new JLabel();
        private final JLabel cleSignataire = new JLabel();
        private final JPanel empreintes = new JPanel(new GridLayout(2, 1, 0, 3));
        private final JTextArea details = texte(5, 40);
        private final JButton cles = AppTheme.btnOutline("Voir les clés publiques");
        private ResultatPaiement resultat;

        CarteResultat() {
            super(new BorderLayout(0, 5));
            JPanel entete = new JPanel(new BorderLayout(0, 6));
            entete.setOpaque(false);
            JPanel statut = new JPanel(new GridLayout(2, 1, 0, 3));
            statut.setOpaque(false);
            nom.setFont(AppTheme.F_BTN);
            statut.add(nom);
            statut.add(etat);
            entete.add(statut, BorderLayout.NORTH);
            empreintes.setOpaque(false);
            cleAttendue.setFont(AppTheme.F_BODY);
            cleSignataire.setFont(AppTheme.F_BODY);
            empreintes.add(cleAttendue);
            empreintes.add(cleSignataire);
            entete.add(empreintes, BorderLayout.CENTER);
            add(entete, BorderLayout.NORTH);

            details.setFont(AppTheme.F_BODY);
            add(defilement(details), BorderLayout.CENTER);
            cles.addActionListener(e -> ouvrirCles());
            add(cles, BorderLayout.SOUTH);
        }

        void choisirMode(boolean fauxServeur) {
            Color accent = fauxServeur ? ROUGE : VERT;
            Color fond = fauxServeur ? new Color(0xFDF0F0) : new Color(0xEDF7EF);
            nom.setText(fauxServeur ? "Faux serveur" : "Paiement normal");
            nom.setForeground(accent);
            setBackground(fond);
            details.setBackground(fond);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(accent),
                    BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        }

        void afficher(String statut, String explication, ResultatPaiement resultat, Color couleur) {
            this.resultat = resultat;
            etat.setText(statut);
            etat.setForeground(couleur);
            etat.setFont(AppTheme.F_BTN);
            cleAttendue.setText(resultat == null ? "" : "Clé attendue (serveur de confiance) · " + resultat.cleAttendue().empreinte());
            cleSignataire.setText(resultat == null ? "" : "Clé du signataire · " + resultat.cleSignataire().empreinte());
            empreintes.setVisible(resultat != null);
            details.setText(resultat == null ? explication
                    : "Comment ? Le client vérifie la signature RSA-PSS avec la clé publique attendue.\n\n"
                    + "Pourquoi ? " + explication);
            details.setCaretPosition(0);
            cles.setEnabled(resultat != null);
        }

        private void ouvrirCles() {
            if (resultat == null) return;
            JTabbedPane comparaison = new JTabbedPane();
            comparaison.addTab("Clé attendue", vueCle(resultat.cleAttendue()));
            comparaison.addTab("Clé du signataire", vueCle(resultat.cleSignataire()));
            JOptionPane.showMessageDialog(this, comparaison, "Clés publiques RSA", JOptionPane.PLAIN_MESSAGE);
        }

        private static JScrollPane vueCle(ClePublique cle) {
            JTextArea contenu = texte(9, 42);
            contenu.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            contenu.setText("Empreinte SHA-256 abrégée : " + cle.empreinte() + "\n\n" + cle.pem());
            contenu.setCaretPosition(0);
            return defilement(contenu);
        }
    }

    private static JTextArea texte(int lignes, int colonnes) {
        JTextArea texte = new JTextArea(lignes, colonnes);
        texte.setEditable(false);
        texte.setLineWrap(true);
        texte.setWrapStyleWord(true);
        texte.setForeground(AppTheme.TEXT_DARK);
        return texte;
    }

    private static JScrollPane defilement(JTextArea texte) {
        JScrollPane defilement = new JScrollPane(texte, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        defilement.setBorder(BorderFactory.createEmptyBorder());
        return defilement;
    }
}
