package chrionline.gui;

import chrionline.dao.*;
import chrionline.db.JsonDB;
import chrionline.model.*;
import chrionline.service.PanierService;
import chrionline.util.FacturePDF;
import chrionline.util.NotificationService;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;

public class PanierPanel extends JPanel {

    private final Panier panier;
    private final Utilisateur utilisateur;
    private final PanierService panierService = new PanierService();
    private final CommandeDAO  commandeDAO    = new CommandeDAO();
    private final PaiementDAO  paiementDAO    = new PaiementDAO();
    private final MainWindow   mainWindow;
    private DefaultTableModel  tableModel;
    private JLabel             totalLabel;

    public PanierPanel(MainWindow mainWindow, Utilisateur utilisateur, Panier panier) {
        this.mainWindow = mainWindow; this.utilisateur = utilisateur; this.panier = panier;
        setLayout(new BorderLayout());
        setBackground(AppTheme.BG_PAGE);
        buildUI();
        rafraichir();
    }

    private void buildUI() {
        String[] cols = {"Produit","Prix unitaire","Quantité","Sous-total","Action"};
        tableModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return c == 4; }
        };
    }

    public void rafraichir() {
        removeAll();

        // ── Header orange ──────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(AppTheme.BG_HEADER);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));
        JLabel title = new JLabel("🛒  Mon Panier");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        int total = panier.getLignes().stream().mapToInt(LignePanier::getQuantite).sum();
        JLabel badge = new JLabel(total + " article(s)");
        badge.setFont(AppTheme.F_BTN);
        badge.setForeground(new Color(0xFFD4BB));
        header.add(title, BorderLayout.WEST);
        header.add(badge, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        if (panier.getLignes().isEmpty()) {
            JPanel empty = new JPanel(new GridBagLayout());
            empty.setBackground(AppTheme.BG_PAGE);
            JPanel card = AppTheme.card();
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setPreferredSize(new Dimension(340, 160));
            JLabel icon = new JLabel("🛒", SwingConstants.CENTER);
            icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 48));
            icon.setAlignmentX(Component.CENTER_ALIGNMENT);
            JLabel msg = AppTheme.label("Votre panier est vide");
            msg.setFont(AppTheme.F_HEADING); msg.setAlignmentX(Component.CENTER_ALIGNMENT);
            JLabel sub = AppTheme.labelMuted("Parcourez notre catalogue pour commencer");
            sub.setAlignmentX(Component.CENTER_ALIGNMENT);
            JButton btn = AppTheme.btnPrimary("→  Voir le catalogue");
            btn.setAlignmentX(Component.CENTER_ALIGNMENT);
            btn.addActionListener(e -> mainWindow.switchTo("catalogue"));
            card.add(Box.createVerticalStrut(16));
            card.add(icon); card.add(Box.createVerticalStrut(8));
            card.add(msg);  card.add(Box.createVerticalStrut(4));
            card.add(sub);  card.add(Box.createVerticalStrut(16));
            card.add(btn);
            empty.add(card);
            add(empty, BorderLayout.CENTER);
        } else {
            tableModel.setRowCount(0);
            for (LignePanier l : panier.getLignes()) {
                tableModel.addRow(new Object[]{
                    l.getProduit().getNom(),
                    String.format("%.2f MAD", l.getProduit().getPrix()),
                    l.getQuantite(),
                    String.format("%.2f MAD", l.getSousTotal()),
                    "✕ Retirer"
                });
            }
            panierService.calculerTotal(panier);

            // Table
            JTable table = new JTable(tableModel);
            table.setFont(AppTheme.F_BODY); table.setRowHeight(44);
            table.setShowGrid(false); table.setBackground(Color.WHITE);
            table.setIntercellSpacing(new Dimension(0, 0));
            table.setSelectionBackground(AppTheme.PRIMARY_LIGHT);

            DefaultTableCellRenderer center = new DefaultTableCellRenderer();
            center.setHorizontalAlignment(SwingConstants.CENTER);
            for (int i=1;i<=3;i++) table.getColumnModel().getColumn(i).setCellRenderer(center);

            // Renderer lignes alternées
            table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
                public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                    Component comp = super.getTableCellRendererComponent(t,v,s,f,r,c);
                    if (!s) comp.setBackground(r%2==0 ? Color.WHITE : AppTheme.TABLE_ALT);
                    if (c>=1&&c<=3) setHorizontalAlignment(SwingConstants.CENTER);
                    if (c==0) { setFont(AppTheme.F_BTN); comp.setForeground(AppTheme.SECONDARY); }
                    return comp;
                }
            });

            table.getTableHeader().setFont(AppTheme.F_BTN);
            table.getTableHeader().setBackground(AppTheme.TABLE_HDR);
            table.getTableHeader().setForeground(Color.WHITE);
            table.getTableHeader().setPreferredSize(new Dimension(0, 38));

            table.getColumnModel().getColumn(0).setPreferredWidth(220);
            table.getColumnModel().getColumn(4).setCellRenderer(new BtnRenderer());
            table.getColumnModel().getColumn(4).setCellEditor(new BtnEditor(new JCheckBox(), this));
            table.getColumnModel().getColumn(4).setPreferredWidth(90);

            JScrollPane scroll = new JScrollPane(table);
            scroll.setBorder(BorderFactory.createLineBorder(AppTheme.CARD_BORDER));

            // Résumé commande
            JPanel summary = buildSummary();

            JPanel center2 = new JPanel(new BorderLayout(0, 0));
            center2.setBackground(AppTheme.BG_PAGE);
            center2.setBorder(new EmptyBorder(16, 20, 16, 20));
            center2.add(scroll, BorderLayout.CENTER);

            add(center2,  BorderLayout.CENTER);
            add(summary,  BorderLayout.EAST);
        }
        revalidate(); repaint();
    }

    private JPanel buildSummary() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 1, 0, 0, AppTheme.CARD_BORDER),
            new EmptyBorder(20, 24, 20, 24)
        ));
        p.setPreferredSize(new Dimension(280, 0));

        JLabel resumeTitle = new JLabel("Résumé de la commande");
        resumeTitle.setFont(AppTheme.F_HEADING);
        resumeTitle.setForeground(AppTheme.SECONDARY);
        resumeTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(resumeTitle);
        p.add(Box.createVerticalStrut(16));

        // Lignes résumé
        double subtotal = panier.getTotal();
        addSummaryRow(p, "Sous-total",   String.format("%.2f MAD", subtotal));
        addSummaryRow(p, "Livraison",    "Gratuite");
        addSummaryRow(p, "TVA (20%)",    String.format("%.2f MAD", subtotal * 0.2));

        p.add(Box.createVerticalStrut(8));
        JSeparator sep = new JSeparator();
        sep.setForeground(AppTheme.CARD_BORDER);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        p.add(sep);
        p.add(Box.createVerticalStrut(8));

        JPanel totalRow = new JPanel(new BorderLayout());
        totalRow.setBackground(Color.WHITE);
        totalRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        JLabel totalTxt = new JLabel("Total TTC");
        totalTxt.setFont(new Font("Segoe UI", Font.BOLD, 15));
        JLabel totalVal = new JLabel(String.format("%.2f MAD", subtotal * 1.2));
        totalVal.setFont(new Font("Segoe UI", Font.BOLD, 17));
        totalVal.setForeground(AppTheme.PRIMARY);
        totalRow.add(totalTxt, BorderLayout.WEST);
        totalRow.add(totalVal, BorderLayout.EAST);
        totalRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(totalRow);
        p.add(Box.createVerticalStrut(20));

        JButton btnCarte = AppTheme.btnPrimary("💳  Payer par carte");
        btnCarte.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnCarte.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btnCarte.setFont(new Font("Segoe UI", Font.BOLD, 14));

        JButton btnFictif = AppTheme.btnOutline("Paiement fictif");
        btnFictif.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnFictif.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JButton btnVider = AppTheme.btnDanger("🗑  Vider le panier");
        btnVider.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnVider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnVider.setBackground(new Color(0xFFF0EE));
        btnVider.setForeground(AppTheme.DANGER);
        btnVider.setBorder(BorderFactory.createLineBorder(new Color(0xFFCCCC), 1, true));

        p.add(btnCarte);
        p.add(Box.createVerticalStrut(8));
        p.add(btnFictif);
        p.add(Box.createVerticalStrut(8));
        p.add(btnVider);
        p.add(Box.createVerticalStrut(16));

        JLabel secure = new JLabel("Simulation de paiement · carte fictive");
        secure.setFont(AppTheme.F_SMALL); secure.setForeground(AppTheme.SUCCESS);
        secure.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(secure);

        btnCarte.addActionListener(e -> {
            Window w = SwingUtilities.getWindowAncestor(this);
            PaiementDialog dialog = new PaiementDialog((JFrame) w, utilisateur, panier, commandeDAO, paiementDAO, () -> {
                panier.getLignes().clear(); panier.setTotal(0);
                rafraichir(); mainWindow.refreshPanierBadge(); mainWindow.switchTo("historique");
            });
            dialog.setVisible(true);
        });

        btnFictif.addActionListener(e -> {
            int ok = JOptionPane.showConfirmDialog(this,
                "Confirmer un paiement fictif de " + String.format("%.2f MAD", panier.getTotal()) + " ?",
                "Paiement fictif", JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                String idCmd = java.util.UUID.randomUUID().toString();
                Commande cmd = new Commande(idCmd, utilisateur.getIdUtilisateur());
                cmd.setMontantTotal(panier.getTotal()); commandeDAO.inserer(cmd);
                commandeDAO.mettreAJourStatut(idCmd, "VALIDEE");

                // Décrémenter stock
                ProduitDAO produitDAO = new ProduitDAO();
                for (LignePanier l : panier.getLignes()) {
                    Produit prod = l.getProduit();
                    int newStock = Math.max(0, prod.getStock() - l.getQuantite());
                    produitDAO.mettreAJourStock(prod.getIdProduit(), newStock);
                    JsonDB.viderCache("produits");
                }

                String idPay = java.util.UUID.randomUUID().toString();
                Paiement pay = new Paiement(idPay, idCmd, utilisateur.getIdUtilisateur(), Paiement.ModePaiement.PAIEMENT_FICTIF, panier.getTotal());
                pay.setStatutPaiement(Paiement.StatutPaiement.ACCEPTE); paiementDAO.inserer(pay);

                // Notification
                NotificationService.envoyerConfirmationCommande(utilisateur, cmd);
                NotificationService.envoyerConfirmationPaiement(utilisateur, pay);

                // Proposer facture
                java.util.List<LignePanier> lignesCopie = new java.util.ArrayList<>(panier.getLignes());
                panier.getLignes().clear(); panier.setTotal(0);

                int facture = JOptionPane.showConfirmDialog(this,
                    "✓  Commande validée !\n\nVoulez-vous générer la facture ?",
                    "Succès", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
                if (facture == JOptionPane.YES_OPTION) {
                    FacturePDF.generer(utilisateur, cmd, pay, lignesCopie);
                }

                rafraichir(); mainWindow.refreshPanierBadge(); mainWindow.switchTo("historique");
            }
        });

        btnVider.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this, "Vider le panier ?", "Confirmation", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                panier.getLignes().clear(); panier.setTotal(0); rafraichir(); mainWindow.refreshPanierBadge();
            }
        });

        return p;
    }

    private void addSummaryRow(JPanel parent, String label, String value) {
        JPanel row = new JPanel(new BorderLayout());
        row.setBackground(Color.WHITE);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel l = AppTheme.labelMuted(label);
        JLabel v = AppTheme.label(value);
        v.setHorizontalAlignment(SwingConstants.RIGHT);
        row.add(l, BorderLayout.WEST);
        row.add(v, BorderLayout.EAST);
        parent.add(row);
        parent.add(Box.createVerticalStrut(4));
    }

    public void supprimerLigne(int row) {
        if (row >= 0 && row < panier.getLignes().size()) {
            panier.getLignes().remove(row); panierService.calculerTotal(panier);
            rafraichir(); mainWindow.refreshPanierBadge();
        }
    }

    static class BtnRenderer extends JButton implements TableCellRenderer {
        public BtnRenderer() {
            setOpaque(true); setBackground(new Color(0xFFF0EE)); setForeground(AppTheme.DANGER);
            setFont(AppTheme.F_SMALL); setBorderPainted(false);
        }
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            setText(v!=null?v.toString():""); return this;
        }
    }

    static class BtnEditor extends DefaultCellEditor {
        private final JButton btn; private final PanierPanel panel; private int row;
        public BtnEditor(JCheckBox cb, PanierPanel pp) {
            super(cb); panel = pp;
            btn = new JButton("✕ Retirer");
            btn.setBackground(new Color(0xFFF0EE)); btn.setForeground(AppTheme.DANGER);
            btn.setFont(AppTheme.F_SMALL); btn.setBorderPainted(false); btn.setOpaque(true);
            btn.addActionListener(e -> { fireEditingStopped(); panel.supprimerLigne(row); });
        }
        public Component getTableCellEditorComponent(JTable t, Object v, boolean s, int r, int c) { row=r; return btn; }
        public Object getCellEditorValue() { return "✕ Retirer"; }
    }
}
