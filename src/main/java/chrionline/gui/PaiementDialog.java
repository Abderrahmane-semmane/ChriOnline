package chrionline.gui;

import chrionline.dao.CommandeDAO;
import chrionline.dao.PaiementDAO;
import chrionline.model.*;
import chrionline.service.SimulateurPaiementChiffre;
import chrionline.service.SimulateurPaiementChiffre.CarteFictive;
import chrionline.service.SimulateurPaiementChiffre.Decision;
import chrionline.service.SimulateurPaiementChiffre.ResultatPaiement;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

/**
 * Dialogue de paiement par carte bancaire — ChriOnline
 * Saisie de carte fictive et échange chiffré avec le simulateur local.
 */
public class PaiementDialog extends JDialog {

    private final Utilisateur  utilisateur;
    private final Panier       panier;
    private final CommandeDAO  commandeDAO;
    private final PaiementDAO  paiementDAO;
    private final Runnable     onSuccess;

    // Champs carte
    private JTextField   numeroCarte;
    private JTextField   nomPorteur;
    private JTextField   dateExpiration;
    private JTextField   cvv;
    private JLabel       statusLabel;
    private final SuiviPaiementFormulaire panneauSuivi = new SuiviPaiementFormulaire();
    private JLabel       cardTypeLabel;
    private JPanel       cardPreview;
    private JToggleButton afficherObservateur;
    private JToggleButton simulerFauxServeur;
    private JButton      btnAnnuler;
    private JButton      btnPayer;
    private JButton      btnRecu;

    // Résultat
    private boolean paiementAccepte = false;

    public PaiementDialog(JFrame parent, Utilisateur utilisateur, Panier panier,
                          CommandeDAO commandeDAO, PaiementDAO paiementDAO,
                          Runnable onSuccess) {
        super(parent, "Paiement sécurisé — ChriOnline", true);
        this.utilisateur  = utilisateur;
        this.panier       = panier;
        this.commandeDAO  = commandeDAO;
        this.paiementDAO  = paiementDAO;
        this.onSuccess    = onSuccess;
        buildUI();
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (paiementAccepte && PaiementDialog.this.onSuccess != null) PaiementDialog.this.onSuccess.run();
            }
        });
        setSize(520, 690);
        setLocationRelativeTo(parent);
        setResizable(false);
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(AppTheme.BG_PAGE);

        // ── Header orange ──────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(AppTheme.PRIMARY);
        header.setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel title = new JLabel("Paiement fictif");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(Color.WHITE);

        JLabel amount = new JLabel(String.format("%.2f MAD", panier.getTotal()));
        amount.setFont(new Font("Segoe UI", Font.BOLD, 22));
        amount.setForeground(Color.WHITE);

        JLabel amountLabel = new JLabel("Montant à payer");
        amountLabel.setFont(AppTheme.F_SMALL);
        amountLabel.setForeground(new Color(0xFFD4BB));

        JPanel amountPanel = new JPanel();
        amountPanel.setLayout(new BoxLayout(amountPanel, BoxLayout.Y_AXIS));
        amountPanel.setBackground(AppTheme.PRIMARY);
        amountPanel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        amountLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        amount.setAlignmentX(Component.RIGHT_ALIGNMENT);
        amountPanel.add(amountLabel);
        amountPanel.add(amount);

        header.add(title,       BorderLayout.WEST);
        header.add(amountPanel, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // ── Contenu ────────────────────────────────────────────────────────
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(AppTheme.BG_PAGE);
        content.setBorder(new EmptyBorder(20, 24, 12, 24));

        // Aperçu carte
        cardPreview = buildCardPreview();
        content.add(cardPreview);
        content.add(Box.createVerticalStrut(16));

        // Formulaire
        content.add(buildFormulaire());
        content.add(Box.createVerticalStrut(8));
        JPanel options = new JPanel(new GridLayout(1, 2, 8, 8));
        options.setOpaque(false);
        options.setAlignmentX(Component.CENTER_ALIGNMENT);
        afficherObservateur = optionPaiement("Observer l’échange",
                "Teste de mauvaises clés sur une copie des octets de ce paiement.");
        simulerFauxServeur = optionPaiement("Faux serveur",
                "Le simulateur signe la réponse avec une autre clé RSA.");
        options.add(afficherObservateur);
        options.add(simulerFauxServeur);
        options.setMaximumSize(new Dimension(440, options.getPreferredSize().height));
        content.add(options);

        JScrollPane formulaire = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        formulaire.setBorder(BorderFactory.createEmptyBorder());
        formulaire.getVerticalScrollBar().setUnitIncrement(16);
        JPanel centre = new JPanel(new BorderLayout());
        centre.add(formulaire, BorderLayout.CENTER);

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(AppTheme.F_BTN);
        JPanel bas = new JPanel(new BorderLayout(0, 6));
        bas.setBackground(AppTheme.BG_PAGE);
        bas.setBorder(new EmptyBorder(6, 16, 10, 16));
        bas.add(statusLabel, BorderLayout.NORTH);
        bas.add(panneauSuivi, BorderLayout.CENTER);
        centre.add(bas, BorderLayout.SOUTH);

        root.add(centre, BorderLayout.CENTER);

        // ── Boutons bas ────────────────────────────────────────────────────
        JPanel btnBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        btnBar.setBackground(Color.WHITE);
        btnBar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.CARD_BORDER));

        JLabel secure = new JLabel("Carte fictive uniquement");
        secure.setFont(AppTheme.F_SMALL);
        secure.setForeground(AppTheme.SUCCESS);

        btnAnnuler = AppTheme.btnOutline("Annuler");
        btnPayer   = AppTheme.btnPrimary("Payer maintenant");
        btnPayer.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnPayer.setPreferredSize(new Dimension(190, 42));
        btnRecu = AppTheme.btnPrimary("Voir le reçu");
        btnRecu.setVisible(false);

        btnBar.add(secure);
        btnBar.add(Box.createHorizontalStrut(20));
        btnBar.add(btnAnnuler);
        btnBar.add(btnPayer);
        btnBar.add(btnRecu);

        root.add(btnBar, BorderLayout.SOUTH);

        btnAnnuler.addActionListener(e -> dispose());
        btnPayer.addActionListener(e -> traiterPaiement());

        setContentPane(root);
    }

    private JToggleButton optionPaiement(String texte, String aide) {
        JToggleButton option = new JToggleButton(texte);
        option.setFont(AppTheme.F_BTN);
        option.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        option.setToolTipText(aide);
        option.getAccessibleContext().setAccessibleName(texte);
        option.addItemListener(e -> option.setText(option.isSelected() ? "✓ " + texte : texte));
        return option;
    }

    // ── Aperçu carte bancaire ──────────────────────────────────────────────
    private JPanel buildCardPreview() {
        JPanel card = new JPanel(null); // layout absolu
        card.setBackground(new Color(0x2C3E50));
        card.setPreferredSize(new Dimension(440, 115));
        card.setMaximumSize(new Dimension(440, 115));
        card.setBorder(BorderFactory.createLineBorder(new Color(0x34495E), 1, true));

        // Bande dorée simulant chip
        JPanel chip = new JPanel();
        chip.setBackground(new Color(0xF1C40F));
        chip.setBounds(20, 30, 40, 30);
        chip.setBorder(BorderFactory.createLineBorder(new Color(0xD4AC0D), 1));
        card.add(chip);

        // Type de carte
        cardTypeLabel = new JLabel("VISA", SwingConstants.RIGHT);
        cardTypeLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        cardTypeLabel.setForeground(new Color(0x1A6BB5));
        cardTypeLabel.setBackground(Color.WHITE);
        cardTypeLabel.setOpaque(true);
        cardTypeLabel.setBounds(350, 20, 70, 30);
        card.add(cardTypeLabel);

        // Numéro masqué
        JLabel numLabel = new JLabel("•••• •••• •••• ••••");
        numLabel.setFont(new Font("Consolas", Font.BOLD, 16));
        numLabel.setForeground(Color.WHITE);
        numLabel.setBounds(20, 70, 280, 25);
        card.add(numLabel);
        // Update en live
        if (numeroCarte != null) {
            numLabel.setText(formatCardPreview(numeroCarte.getText()));
        }

        // Expiration
        JLabel expLabel = new JLabel("MM/AA");
        expLabel.setFont(new Font("Consolas", Font.PLAIN, 12));
        expLabel.setForeground(new Color(0xBDC3C7));
        expLabel.setBounds(320, 70, 80, 25);
        card.add(expLabel);

        return card;
    }

    // ── Formulaire ─────────────────────────────────────────────────────────
    private JPanel buildFormulaire() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(AppTheme.BG_PAGE);
        form.setAlignmentX(Component.LEFT_ALIGNMENT);

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(4, 0, 4, 8);
        g.anchor = GridBagConstraints.WEST;

        // Numéro de carte (ligne entière)
        numeroCarte   = AppTheme.field(20);
        nomPorteur    = AppTheme.field(20);
        dateExpiration = AppTheme.field(6);
        cvv           = AppTheme.field(4);

        numeroCarte.putClientProperty("JTextField.placeholderText", "1234 5678 9012 3456");
        nomPorteur.putClientProperty("JTextField.placeholderText", "NOM PRÉNOM");
        dateExpiration.putClientProperty("JTextField.placeholderText", "MM/AA");
        cvv.putClientProperty("JTextField.placeholderText", "123");

        // Regrouper jusqu’à 19 chiffres par blocs de quatre.
        ((AbstractDocument) numeroCarte.getDocument()).setDocumentFilter(new DocumentFilter() {
            public void insertString(FilterBypass fb, int off, String s, AttributeSet attr) throws BadLocationException {
                replace(fb, off, 0, s, attr);
            }
            public void replace(FilterBypass fb, int off, int len, String s, AttributeSet attr) throws BadLocationException {
                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                String clean = (current.substring(0, off) + (s != null ? s : "") + current.substring(off + len)).replaceAll("[^0-9]", "");
                if (clean.length() > 19) return;
                fb.replace(0, fb.getDocument().getLength(), formatCard(clean), attr);
                updateCardType(clean);
            }
        });

        // Formatter date MM/AA
        ((AbstractDocument) dateExpiration.getDocument()).setDocumentFilter(new DocumentFilter() {
            public void insertString(FilterBypass fb, int off, String s, AttributeSet attr) throws BadLocationException {
                replace(fb, off, 0, s, attr);
            }
            public void replace(FilterBypass fb, int off, int len, String s, AttributeSet attr) throws BadLocationException {
                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                String clean = (current.substring(0, off) + (s != null ? s : "") + current.substring(off + len)).replaceAll("[^0-9]", "");
                if (clean.length() > 4) return;
                String fmt = clean.length() >= 3 ? clean.substring(0,2) + "/" + clean.substring(2) : clean;
                fb.replace(0, fb.getDocument().getLength(), fmt, attr);
            }
        });

        // CVV max 4 chiffres
        ((AbstractDocument) cvv.getDocument()).setDocumentFilter(new DocumentFilter() {
            public void insertString(FilterBypass fb, int off, String s, AttributeSet attr) throws BadLocationException {
                replace(fb, off, 0, s, attr);
            }
            public void replace(FilterBypass fb, int off, int len, String s, AttributeSet attr) throws BadLocationException {
                String clean = (s != null ? s : "").replaceAll("[^0-9]", "");
                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                String result = current.substring(0, off) + clean + current.substring(off + len);
                if (result.length() > 4) return;
                fb.replace(off, len, clean, attr);
            }
        });

        // NOM en majuscule
        nomPorteur.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                int pos = nomPorteur.getCaretPosition();
                String upper = nomPorteur.getText().toUpperCase();
                nomPorteur.setText(upper);
                try { nomPorteur.setCaretPosition(Math.min(pos, upper.length())); } catch (Exception ignored) {}
            }
        });

        // Layout
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2; g.weightx = 1;
        form.add(labelField("Numéro de carte"), g);
        g.gridy = 1;
        form.add(numeroCarte, g);

        g.gridy = 2; g.gridwidth = 2;
        form.add(labelField("Nom du porteur"), g);
        g.gridy = 3;
        form.add(nomPorteur, g);

        g.gridy = 4; g.gridwidth = 1; g.weightx = 0.5;
        form.add(labelField("Date d'expiration"), g);
        g.gridx = 1;
        form.add(labelField("CVV"), g);

        g.gridy = 5; g.gridx = 0;
        dateExpiration.setPreferredSize(new Dimension(140, 38));
        form.add(dateExpiration, g);
        g.gridx = 1;
        cvv.setPreferredSize(new Dimension(100, 38));
        form.add(cvv, g);

        return form;
    }

    private JLabel labelField(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(AppTheme.TEXT_GRAY);
        return l;
    }

    // ── Traitement paiement ────────────────────────────────────────────────
    private void traiterPaiement() {
        CarteFictive carte = new CarteFictive(numeroCarte.getText().replace(" ", ""),
                nomPorteur.getText().trim(), dateExpiration.getText().trim(), cvv.getText().trim());
        String erreur = carte.erreurFormulaire();
        if (erreur != null) {
            showError(erreur);
            return;
        }
        long montantCentimes = Math.round(panier.getTotal() * 100);
        if (montantCentimes <= 0) {
            showError("Le montant du panier doit être positif.");
            return;
        }
        boolean observer = afficherObservateur.isSelected();
        boolean fauxServeur = simulerFauxServeur.isSelected();
        cvv.setText("");
        activerFormulaire(false);
        panneauSuivi.commencer(fauxServeur);
        showStatus("Vérification du paiement en cours…", AppTheme.WARNING);
        new SwingWorker<ResultatPaiement, Void>() {
            @Override
            protected ResultatPaiement doInBackground() throws Exception {
                return SimulateurPaiementChiffre.verifierPaiement(carte, montantCentimes, observer, fauxServeur, ligne -> {});
            }

            @Override
            protected void done() {
                try {
                    ResultatPaiement resultat = get();
                    if (resultat.decision() == Decision.ACCEPTE) {
                        validerPaiement(carte.porteur(), carte.numero().substring(carte.numero().length() - 4));
                        panneauSuivi.terminer(fauxServeur, resultat, observer);
                        return;
                    }
                    showError(resultat.decision() == Decision.SIGNATURE_REJETEE
                            ? "Paiement refusé · signature RSA-PSS invalide." : "Paiement fictif refusé.");
                    panneauSuivi.terminer(fauxServeur, resultat, observer);
                } catch (ExecutionException e) {
                    showError("L’échange chiffré a échoué.");
                    panneauSuivi.interrompre();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("L’échange chiffré a été interrompu.");
                    panneauSuivi.interrompre();
                }
                activerFormulaire(true);
            }
        }.execute();
    }

    private void activerFormulaire(boolean actif) {
        btnPayer.setEnabled(actif);
        btnAnnuler.setEnabled(actif);
        numeroCarte.setEnabled(actif);
        nomPorteur.setEnabled(actif);
        dateExpiration.setEnabled(actif);
        cvv.setEnabled(actif);
        afficherObservateur.setEnabled(actif);
        simulerFauxServeur.setEnabled(actif);
        setDefaultCloseOperation(actif ? DISPOSE_ON_CLOSE : DO_NOTHING_ON_CLOSE);
    }

    private void validerPaiement(String nom, String finCarte) {
        String idCmd = UUID.randomUUID().toString();
        Commande cmd = new Commande(idCmd, utilisateur.getIdUtilisateur());
        cmd.setMontantTotal(panier.getTotal());
        commandeDAO.inserer(cmd);
        commandeDAO.mettreAJourStatut(idCmd, "VALIDEE");

        String idPay = UUID.randomUUID().toString();
        Paiement pay = new Paiement(idPay, idCmd, utilisateur.getIdUtilisateur(),
                Paiement.ModePaiement.CARTE_BANCAIRE, panier.getTotal());
        pay.setStatutPaiement(Paiement.StatutPaiement.ACCEPTE);
        paiementDAO.inserer(pay);
        paiementDAO.mettreAJourStatut(idPay, "ACCEPTE");
        paiementAccepte = true;

        chrionline.dao.ProduitDAO produitDAO = new chrionline.dao.ProduitDAO();
        for (LignePanier ligne : panier.getLignes()) {
            int stock = Math.max(0, ligne.getProduit().getStock() - ligne.getQuantite());
            produitDAO.mettreAJourStock(ligne.getProduit().getIdProduit(), stock);
            chrionline.db.JsonDB.viderCache("produits");
        }
        chrionline.util.NotificationService.envoyerConfirmationCommande(utilisateur, commandeDAO.trouverParId(idCmd));
        chrionline.util.NotificationService.envoyerConfirmationPaiement(utilisateur, paiementDAO.trouverParId(idPay));
        numeroCarte.setText("");
        nomPorteur.setText("");
        dateExpiration.setText("");
        btnPayer.setVisible(false);
        btnRecu.addActionListener(e -> afficherRecu(idCmd, idPay, nom, finCarte));
        btnRecu.setVisible(true);
        btnAnnuler.setText("Terminer");
        btnAnnuler.setEnabled(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        showStatus("Paiement fictif accepté.", AppTheme.SUCCESS);
    }

    private void afficherRecu(String idCmd, String idPay, String nom, String finCarte) {
        String masque = "**** **** **** " + finCarte;
        String nomHtml = nom.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        JOptionPane.showMessageDialog(this,
            "<html><div style='font-family:Segoe UI;width:320px;'>" +
            "<div style='background:#FF6B35;padding:12px;border-radius:8px 8px 0 0;text-align:center;'>" +
            "<span style='color:white;font-size:18px;font-weight:bold;'>✓ Paiement Accepté</span></div>" +
            "<div style='padding:16px;background:#FFF8F2;border:1px solid #FFE0CC;border-radius:0 0 8px 8px;'>" +
            "<table style='width:100%;font-size:13px;'>" +
            "<tr><td style='color:#7F8C8D;padding:3px 0;'>Porteur</td><td style='text-align:right;font-weight:bold;'>" + nomHtml + "</td></tr>" +
            "<tr><td style='color:#7F8C8D;padding:3px 0;'>Carte</td><td style='text-align:right;'>" + masque + "</td></tr>" +
            "<tr><td style='color:#7F8C8D;padding:3px 0;'>Montant</td><td style='text-align:right;font-weight:bold;color:#FF6B35;font-size:16px;'>" + String.format("%.2f MAD", panier.getTotal()) + "</td></tr>" +
            "<tr><td style='color:#7F8C8D;padding:3px 0;'>N° Commande</td><td style='text-align:right;font-size:11px;'>" + idCmd.substring(0,8) + "...</td></tr>" +
            "<tr><td style='color:#7F8C8D;padding:3px 0;'>N° Transaction</td><td style='text-align:right;font-size:11px;'>" + idPay.substring(0,8) + "...</td></tr>" +
            "</table>" +
            "<div style='text-align:center;margin-top:12px;color:#27AE60;font-size:12px;'>Simulation de paiement locale</div>" +
            "<div style='text-align:center;margin-top:6px;color:#95A5A6;font-size:11px;'>Merci pour votre achat sur ChriOnline !</div>" +
            "</div></div></html>",
            "Reçu de paiement", JOptionPane.INFORMATION_MESSAGE);

        // Proposer facture HTML
        int choix = JOptionPane.showConfirmDialog(this,
            "Voulez-vous générer et ouvrir la facture (HTML) ?",
            "Générer facture", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choix == JOptionPane.YES_OPTION) {
            chrionline.model.Commande cmd = commandeDAO.trouverParId(idCmd);
            chrionline.model.Paiement pay = paiementDAO.trouverParId(idPay);
            chrionline.util.FacturePDF.generer(utilisateur, cmd, pay, panier.getLignes());
        }
    }

    // ── Utilitaires ────────────────────────────────────────────────────────

    private String formatCard(String digits) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && i % 4 == 0) sb.append(' ');
            sb.append(digits.charAt(i));
        }
        return sb.toString();
    }

    private String formatCardPreview(String text) {
        String digits = text.replaceAll("[^0-9]", "");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            if (i > 0 && i % 4 == 0) sb.append(' ');
            sb.append(i < digits.length() ? digits.charAt(i) : '•');
        }
        return sb.toString();
    }

    private void updateCardType(String digits) {
        if (digits.startsWith("4"))      { cardTypeLabel.setText("VISA");       cardTypeLabel.setForeground(new Color(0x1A6BB5)); }
        else if (digits.startsWith("5")) { cardTypeLabel.setText("MC");         cardTypeLabel.setForeground(new Color(0xEB5757)); }
        else if (digits.startsWith("3")) { cardTypeLabel.setText("AMEX");       cardTypeLabel.setForeground(new Color(0x2E86AB)); }
        else                             { cardTypeLabel.setText("CARTE");      cardTypeLabel.setForeground(Color.LIGHT_GRAY); }
    }

    private void showError(String msg)        { statusLabel.setForeground(AppTheme.DANGER);  statusLabel.setText("✗  " + msg); }
    private void showStatus(String msg, Color c) { statusLabel.setForeground(c); statusLabel.setText(msg); }

    public boolean isPaiementAccepte() { return paiementAccepte; }
}
