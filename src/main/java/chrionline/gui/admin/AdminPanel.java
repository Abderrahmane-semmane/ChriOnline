package chrionline.gui.admin;

import chrionline.dao.*;
import chrionline.model.*;
import chrionline.db.JsonDB;
import chrionline.gui.AppTheme;
import chrionline.util.NotificationService;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;

/**
 * Interface Administrateur — ChriOnline
 * Onglets : Produits | Utilisateurs | Commandes | Statistiques
 */
public class AdminPanel extends JPanel {

    private final ProduitDAO     produitDAO     = new ProduitDAO();
    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private final CommandeDAO    commandeDAO    = new CommandeDAO();
    private final PaiementDAO    paiementDAO    = new PaiementDAO();

    public AdminPanel() {
        setLayout(new BorderLayout());
        setBackground(AppTheme.BG_PAGE);
        buildUI();
    }

    private void buildUI() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(0x2C3E50));
        header.setBorder(new EmptyBorder(14, 20, 14, 20));
        JLabel title = new JLabel("⚙️  Panneau Administrateur");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        JLabel badge = AppTheme.badge("ADMIN", AppTheme.PRIMARY, Color.WHITE);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.add(title, BorderLayout.WEST);
        header.add(badge, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(AppTheme.F_BTN);
        tabs.setBackground(AppTheme.BG_PAGE);
        tabs.addTab("🛍️  Produits",      buildProduitsTab());
        tabs.addTab("👥  Utilisateurs",   buildUtilisateursTab());
        tabs.addTab("📦  Commandes",      buildCommandesTab());
        tabs.addTab("📊  Statistiques",   buildStatsTab());
        add(tabs, BorderLayout.CENTER);
    }

    // ═══════════════════════════════════════════════════════════
    // ONGLET PRODUITS — Ajout / Modification / Suppression + stock
    // ═══════════════════════════════════════════════════════════
    private JPanel buildProduitsTab() {
        JPanel p = new JPanel(new BorderLayout(0, 0));
        p.setBackground(AppTheme.BG_PAGE);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        toolbar.setBackground(Color.WHITE);
        toolbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.CARD_BORDER));

        JButton btnAjouter  = AppTheme.btnPrimary("+ Ajouter produit");
        JButton btnModifier = AppTheme.btnOutline("✏️  Modifier");
        JButton btnSuppr    = AppTheme.btnDanger("🗑  Supprimer");
        JButton btnStock    = AppTheme.btnOutline("📦  Modifier stock");
        JButton btnRefresh  = AppTheme.btnOutline("↻  Actualiser");

        toolbar.add(btnAjouter); toolbar.add(btnModifier);
        toolbar.add(btnSuppr);   toolbar.add(btnStock); toolbar.add(btnRefresh);
        p.add(toolbar, BorderLayout.NORTH);

        String[] cols = {"ID","Nom","Description","Prix (MAD)","Stock","Catégorie","État stock"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        chargerProduits(model);

        JTable table = buildTable(model);
        table.getColumnModel().getColumn(0).setPreferredWidth(40);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(2).setPreferredWidth(180);
        table.getColumnModel().getColumn(3).setPreferredWidth(80);
        table.getColumnModel().getColumn(4).setPreferredWidth(55);
        table.getColumnModel().getColumn(5).setPreferredWidth(100);
        table.getColumnModel().getColumn(6).setPreferredWidth(90);

        // Colorer stock + état
        table.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t,v,s,f,r,c);
                setHorizontalAlignment(SwingConstants.CENTER);
                try {
                    int stock = Integer.parseInt(v.toString());
                    setForeground(stock == 0 ? AppTheme.DANGER : stock <= 3 ? new Color(0xE67E22) : AppTheme.SUCCESS);
                    setFont(stock <= 3 ? AppTheme.F_BTN : AppTheme.F_BODY);
                } catch (Exception ignored) {}
                return comp;
            }
        });
        table.getColumnModel().getColumn(6).setCellRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t,v,s,f,r,c);
                setHorizontalAlignment(SwingConstants.CENTER);
                String val = v != null ? v.toString() : "";
                setForeground(switch(val) {
                    case "RUPTURE"  -> AppTheme.DANGER;
                    case "CRITIQUE" -> new Color(0xE67E22);
                    default         -> AppTheme.SUCCESS;
                });
                return comp;
            }
        });

        p.add(new JScrollPane(table), BorderLayout.CENTER);

        // Légende stock
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 6));
        legend.setBackground(Color.WHITE);
        legend.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.CARD_BORDER));
        addLegend(legend, "● Disponible (> 5)", AppTheme.SUCCESS);
        addLegend(legend, "● Critique (1-5)",    new Color(0xE67E22));
        addLegend(legend, "● Rupture (0)",        AppTheme.DANGER);
        p.add(legend, BorderLayout.SOUTH);

        // ACTIONS
        btnAjouter.addActionListener(e -> {
            ProduitDialog dialog = new ProduitDialog(SwingUtilities.getWindowAncestor(this), null);
            dialog.setVisible(true);
            if (dialog.getProduit() != null) {
                produitDAO.inserer(dialog.getProduit());
                JsonDB.viderCache("produits");
                chargerProduits(model);
                showSuccess("Produit ajouté : " + dialog.getProduit().getNom());
            }
        });

        btnModifier.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { showErreur("Sélectionnez un produit à modifier."); return; }
            int id = Integer.parseInt(model.getValueAt(row, 0).toString());
            Produit pr = produitDAO.trouverParId(id);
            if (pr == null) { showErreur("Produit introuvable."); return; }
            ProduitDialog dialog = new ProduitDialog(SwingUtilities.getWindowAncestor(this), pr);
            dialog.setVisible(true);
            if (dialog.getProduit() != null) {
                Produit updated = dialog.getProduit();
                JsonDB.insererAvecId("produits", new String[]{
                    String.valueOf(id),
                    JsonDB.esc(updated.getNom()), JsonDB.esc(updated.getDescription()),
                    String.valueOf(updated.getPrix()), String.valueOf(updated.getStock()),
                    JsonDB.esc(updated.getCategorie())
                });
                JsonDB.viderCache("produits");
                chargerProduits(model);
                showSuccess("Produit modifié : " + updated.getNom());
            }
        });

        btnSuppr.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { showErreur("Sélectionnez un produit à supprimer."); return; }
            int id   = Integer.parseInt(model.getValueAt(row, 0).toString());
            String nom = model.getValueAt(row, 1).toString();
            if (confirmer("Supprimer définitivement \"" + nom + "\" ?")) {
                JsonDB.supprimer("produits", String.valueOf(id));
                JsonDB.viderCache("produits");
                chargerProduits(model);
                showSuccess("Produit supprimé : " + nom);
            }
        });

        btnStock.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { showErreur("Sélectionnez un produit."); return; }
            int id   = Integer.parseInt(model.getValueAt(row, 0).toString());
            String nom = model.getValueAt(row, 1).toString();
            String rep = JOptionPane.showInputDialog(this,
                "Nouveau stock pour \"" + nom + "\" :", model.getValueAt(row, 4));
            if (rep == null) return;
            try {
                int newStock = Integer.parseInt(rep.trim());
                if (newStock < 0) { showErreur("Le stock ne peut pas être négatif."); return; }
                JsonDB.mettreAJour("produits", String.valueOf(id), 4, String.valueOf(newStock));
                JsonDB.viderCache("produits");
                chargerProduits(model);
                showSuccess("Stock mis à jour → " + newStock + " unités");
            } catch (NumberFormatException ex) { showErreur("Valeur invalide."); }
        });

        btnRefresh.addActionListener(e -> { JsonDB.viderCache("produits"); chargerProduits(model); });
        return p;
    }

    private void chargerProduits(DefaultTableModel model) {
        model.setRowCount(0);
        JsonDB.lire("produits").forEach(r -> {
            if (r.length >= 6) {
                int stock;
                try { stock = Integer.parseInt(r[4].trim()); } catch (Exception ex) { stock = 0; }
                String etat = stock == 0 ? "RUPTURE" : stock <= 5 ? "CRITIQUE" : "OK";
                model.addRow(new Object[]{
                    r[0].trim(), r[1].trim(), r[2].trim(),
                    r[3].trim(), stock, r[5].trim(), etat
                });
            }
        });
    }

    // ═══════════════════════════════════════════════════════════
    // ONGLET UTILISATEURS
    // ═══════════════════════════════════════════════════════════
    private JPanel buildUtilisateursTab() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(AppTheme.BG_PAGE);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        toolbar.setBackground(Color.WHITE);
        toolbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.CARD_BORDER));
        JButton btnSuppr    = AppTheme.btnDanger("🗑  Supprimer");
        JButton btnPromoter = AppTheme.btnOutline("⬆  Promouvoir admin");
        JButton btnDegrade  = AppTheme.btnOutline("⬇  Rétrograder client");
        JButton btnRefresh  = AppTheme.btnOutline("↻  Actualiser");
        toolbar.add(btnSuppr); toolbar.add(btnPromoter); toolbar.add(btnDegrade); toolbar.add(btnRefresh);
        p.add(toolbar, BorderLayout.NORTH);

        String[] cols = {"ID","Nom","Email","Adresse","Rôle"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        chargerUtilisateurs(model);

        JTable table = buildTable(model);
        table.getColumnModel().getColumn(0).setPreferredWidth(40);
        table.getColumnModel().getColumn(1).setPreferredWidth(140);
        table.getColumnModel().getColumn(2).setPreferredWidth(200);
        table.getColumnModel().getColumn(3).setPreferredWidth(180);
        table.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t,v,s,f,r,c);
                setHorizontalAlignment(SwingConstants.CENTER);
                String val = v != null ? v.toString() : "";
                setForeground("admin".equalsIgnoreCase(val) ? AppTheme.PRIMARY : AppTheme.ACCENT_BLUE);
                setFont("admin".equalsIgnoreCase(val) ? AppTheme.F_BTN : AppTheme.F_BODY);
                return comp;
            }
        });

        p.add(new JScrollPane(table), BorderLayout.CENTER);

        btnSuppr.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { showErreur("Sélectionnez un utilisateur."); return; }
            String id = model.getValueAt(row, 0).toString();
            String nom = model.getValueAt(row, 1).toString();
            if (confirmer("Supprimer l'utilisateur \"" + nom + "\" ?")) {
                JsonDB.supprimer("utilisateurs", id); JsonDB.viderCache("utilisateurs");
                chargerUtilisateurs(model); showSuccess("Utilisateur supprimé : " + nom);
            }
        });
        btnPromoter.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { showErreur("Sélectionnez un utilisateur."); return; }
            String id = model.getValueAt(row, 0).toString();
            String nom = model.getValueAt(row, 1).toString();
            JsonDB.mettreAJour("utilisateurs", id, 5, "admin");
            JsonDB.viderCache("utilisateurs"); chargerUtilisateurs(model);
            showSuccess(nom + " est maintenant administrateur.");
        });
        btnDegrade.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { showErreur("Sélectionnez un utilisateur."); return; }
            String id = model.getValueAt(row, 0).toString();
            JsonDB.mettreAJour("utilisateurs", id, 5, "client");
            JsonDB.viderCache("utilisateurs"); chargerUtilisateurs(model);
            showSuccess("Rôle réinitialisé → client");
        });
        btnRefresh.addActionListener(e -> { JsonDB.viderCache("utilisateurs"); chargerUtilisateurs(model); });
        return p;
    }

    private void chargerUtilisateurs(DefaultTableModel model) {
        model.setRowCount(0);
        JsonDB.lire("utilisateurs").forEach(r -> {
            if (r.length >= 3) model.addRow(new Object[]{
                r[0].trim(), r[1].trim(), r[2].trim(),
                r.length > 4 ? r[4].trim() : "",
                r.length > 5 ? r[5].trim() : "client"
            });
        });
    }

    // ═══════════════════════════════════════════════════════════
    // ONGLET COMMANDES — Gestion complète des statuts
    // ═══════════════════════════════════════════════════════════
    private JPanel buildCommandesTab() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(AppTheme.BG_PAGE);

        // Toolbar avec workflow visuel
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        toolbar.setBackground(Color.WHITE);
        toolbar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.CARD_BORDER));

        // Boutons statut direct (workflow linéaire)
        JButton btnValider  = AppTheme.btnSuccess("✓ Valider");
        JButton btnExpedier = AppTheme.btnPrimary("🚚 Expédier");
        JButton btnLivrer   = AppTheme.btnOutline("✅ Livrer");
        JButton btnAnnuler  = AppTheme.btnDanger("✗ Annuler");
        JButton btnRefresh  = AppTheme.btnOutline("↻ Actualiser");

        toolbar.add(new JLabel("Action : "));
        toolbar.add(btnValider); toolbar.add(btnExpedier);
        toolbar.add(btnLivrer);  toolbar.add(btnAnnuler);
        toolbar.add(Box.createHorizontalStrut(20)); toolbar.add(btnRefresh);
        p.add(toolbar, BorderLayout.NORTH);

        // Workflow guide
        JPanel workflow = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 4));
        workflow.setBackground(new Color(0xFFF8F2));
        workflow.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.CARD_BORDER));
        addWorkflowStep(workflow, "EN_ATTENTE", new Color(0x95A5A6));
        addArrow(workflow);
        addWorkflowStep(workflow, "VALIDÉE",    AppTheme.SUCCESS);
        addArrow(workflow);
        addWorkflowStep(workflow, "EXPÉDIÉE",   AppTheme.PRIMARY);
        addArrow(workflow);
        addWorkflowStep(workflow, "LIVRÉE",     AppTheme.ACCENT_BLUE);
        addSeparator(workflow);
        addWorkflowStep(workflow, "ANNULÉE",    AppTheme.DANGER);
        p.add(workflow, BorderLayout.CENTER);

        // Table
        String[] cols = {"N° Commande","Client (ID)","Statut","Montant (MAD)","Progression"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        chargerCommandes(model);

        JTable table = buildTable(model);
        table.getColumnModel().getColumn(0).setPreferredWidth(240);
        table.getColumnModel().getColumn(1).setPreferredWidth(70);
        table.getColumnModel().getColumn(2).setPreferredWidth(100);
        table.getColumnModel().getColumn(3).setPreferredWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(150);

        // Renderer statut coloré
        table.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t,v,s,f,r,c);
                setHorizontalAlignment(SwingConstants.CENTER);
                setFont(AppTheme.F_BTN);
                String st = v != null ? v.toString() : "";
                setForeground(switch(st) {
                    case "VALIDEE","VALIDÉE"   -> AppTheme.SUCCESS;
                    case "ANNULEE","ANNULÉE"   -> AppTheme.DANGER;
                    case "EXPEDIEE","EXPÉDIÉE" -> AppTheme.PRIMARY;
                    case "LIVREE","LIVRÉE"     -> AppTheme.ACCENT_BLUE;
                    default                    -> AppTheme.TEXT_GRAY;
                });
                return comp;
            }
        });

        // Renderer barre progression
        table.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 8));
                bar.setBackground(s ? table.getSelectionBackground() : (r%2==0 ? Color.WHITE : AppTheme.TABLE_ALT));
                String statut = t.getValueAt(r, 2) != null ? t.getValueAt(r, 2).toString() : "";
                int step = switch(statut) {
                    case "VALIDEE","VALIDÉE"   -> 1;
                    case "EXPEDIEE","EXPÉDIÉE" -> 2;
                    case "LIVREE","LIVRÉE"     -> 3;
                    case "ANNULEE","ANNULÉE"   -> -1;
                    default                    -> 0;
                };
                if (step == -1) {
                    JLabel l = new JLabel("ANNULÉE"); l.setForeground(AppTheme.DANGER); l.setFont(AppTheme.F_BADGE); bar.add(l);
                } else {
                    String[] steps = {"●","●","●","●"};
                    Color[] colors = {
                        step>=0?AppTheme.TEXT_GRAY:new Color(0xDDD),
                        step>=1?AppTheme.SUCCESS:new Color(0xDDD),
                        step>=2?AppTheme.PRIMARY:new Color(0xDDD),
                        step>=3?AppTheme.ACCENT_BLUE:new Color(0xDDD)
                    };
                    String[] labels = {"Attente","Validée","Expédiée","Livrée"};
                    for (int i=0; i<4; i++) {
                        JLabel dot = new JLabel(steps[i]); dot.setForeground(colors[i]); dot.setFont(new Font("Segoe UI",Font.BOLD,14)); bar.add(dot);
                        if (i<3) { JLabel dash=new JLabel("—"); dash.setForeground(new Color(0xCCC)); dash.setFont(AppTheme.F_SMALL); bar.add(dash); }
                    }
                }
                return bar;
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        // Replace center panel
        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.add(workflow, BorderLayout.NORTH);
        mainArea.add(scroll,   BorderLayout.CENTER);
        p.add(mainArea, BorderLayout.CENTER);

        // ACTIONS
        btnValider.addActionListener(e  -> changerStatut(table, model, "VALIDEE",  "Commande validée ✓"));
        btnExpedier.addActionListener(e -> changerStatut(table, model, "EXPEDIEE", "Commande expédiée 🚚"));
        btnLivrer.addActionListener(e   -> changerStatut(table, model, "LIVREE",   "Commande livrée ✅"));
        btnAnnuler.addActionListener(e  -> {
            int row = table.getSelectedRow();
            if (row < 0) { showErreur("Sélectionnez une commande."); return; }
            if (confirmer("Annuler cette commande ? Cette action est irréversible."))
                changerStatut(table, model, "ANNULEE", "Commande annulée");
        });
        btnRefresh.addActionListener(e -> { JsonDB.viderCache("commandes"); chargerCommandes(model); });
        return p;
    }

    private void changerStatut(JTable table, DefaultTableModel model, String statut, String msg) {
        int row = table.getSelectedRow();
        if (row < 0) { showErreur("Sélectionnez une commande."); return; }
        String id = model.getValueAt(row, 0).toString();
        commandeDAO.mettreAJourStatut(id, statut);
        JsonDB.viderCache("commandes");
        chargerCommandes(model);
        // Re-sélectionner la ligne
        for (int i=0; i<model.getRowCount(); i++) {
            if (model.getValueAt(i,0).toString().equals(id)) { table.setRowSelectionInterval(i,i); break; }
        }
        showSuccess(msg);
    }

    private void chargerCommandes(DefaultTableModel model) {
        model.setRowCount(0);
        JsonDB.lire("commandes").forEach(r -> {
            if (r.length >= 4) {
                String statut = r[2].trim();
                int step = switch(statut) {
                    case "VALIDEE"  -> 1; case "EXPEDIEE" -> 2;
                    case "LIVREE"   -> 3; case "ANNULEE"  -> -1;
                    default -> 0;
                };
                model.addRow(new Object[]{
                    r[0].trim(), r[1].trim(), statut,
                    r[3].trim() + " MAD", step
                });
            }
        });
    }

    // ═══════════════════════════════════════════════════════════
    // ONGLET STATISTIQUES
    // ═══════════════════════════════════════════════════════════
    private JPanel buildStatsTab() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(AppTheme.BG_PAGE);
        p.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel grid = new JPanel(new GridLayout(2, 3, 16, 16));
        grid.setBackground(AppTheme.BG_PAGE);

        int nbProduits  = JsonDB.compter("produits");
        int nbUsers     = JsonDB.compter("utilisateurs");
        int nbCommandes = JsonDB.compter("commandes");
        int nbPaiements = JsonDB.compter("paiements");

        double totalCA = JsonDB.lire("commandes").stream()
            .filter(r -> r.length > 2 && (r[2].trim().equals("VALIDEE")||r[2].trim().equals("LIVREE")||r[2].trim().equals("EXPEDIEE")))
            .mapToDouble(r -> { try { return Double.parseDouble(r[3].trim()); } catch(Exception e){ return 0; } })
            .sum();

        long stockBas = JsonDB.lire("produits").stream()
            .filter(r -> r.length > 4)
            .filter(r -> { try { return Integer.parseInt(r[4].trim()) <= 5; } catch(Exception e){ return false; } })
            .count();

        long commandesValidees = JsonDB.lire("commandes").stream()
            .filter(r -> r.length > 2 && r[2].trim().equals("VALIDEE")).count();

        grid.add(buildStatBox("Produits",        String.valueOf(nbProduits),               "🛍️", new Color(0xEBF5FF), AppTheme.ACCENT_BLUE));
        grid.add(buildStatBox("Clients",         String.valueOf(nbUsers),                  "👥", new Color(0xFFF0E8), AppTheme.PRIMARY));
        grid.add(buildStatBox("Commandes total", String.valueOf(nbCommandes),              "📦", new Color(0xEAFAF1), AppTheme.SUCCESS));
        grid.add(buildStatBox("Paiements",       String.valueOf(nbPaiements),              "💳", new Color(0xFFF9E6), AppTheme.WARNING));
        grid.add(buildStatBox("Chiffre affaires", String.format("%.0f MAD", totalCA),     "💰", new Color(0xFEF9E7), new Color(0xD68910)));
        grid.add(buildStatBox("Stock critique",  String.valueOf(stockBas) + " produit(s)","⚠️", new Color(0xFEECEC), AppTheme.DANGER));

        p.add(grid);
        return p;
    }

    private JPanel buildStatBox(String label, String value, String icon, Color bg, Color fg) {
        JPanel card = new JPanel(new BorderLayout(12, 0));
        card.setBackground(bg);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(fg, 1, true),
            new EmptyBorder(18, 20, 18, 20)
        ));
        JLabel iconL = new JLabel(icon);
        iconL.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 32));
        JPanel info = new JPanel(); info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBackground(bg);
        JLabel val = new JLabel(value); val.setFont(new Font("Segoe UI", Font.BOLD, 22)); val.setForeground(fg);
        JLabel lbl = new JLabel(label); lbl.setFont(AppTheme.F_BODY); lbl.setForeground(AppTheme.TEXT_GRAY);
        info.add(val); info.add(lbl);
        card.add(iconL, BorderLayout.WEST); card.add(info, BorderLayout.CENTER);
        return card;
    }

    // ═══════════════════════════════════════════════════════════
    // UTILITAIRES
    // ═══════════════════════════════════════════════════════════
    private JTable buildTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFont(AppTheme.F_BODY); table.setRowHeight(38); table.setShowGrid(false);
        table.setBackground(Color.WHITE); table.setSelectionBackground(AppTheme.PRIMARY_LIGHT);
        table.getTableHeader().setFont(AppTheme.F_BTN);
        table.getTableHeader().setBackground(AppTheme.TABLE_HDR);
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setPreferredSize(new Dimension(0, 36));
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t,v,s,f,r,c);
                if (!s) comp.setBackground(r%2==0 ? Color.WHITE : AppTheme.TABLE_ALT);
                return comp;
            }
        });
        return table;
    }

    private void addLegend(JPanel p, String text, Color color) {
        JLabel l = new JLabel(text); l.setFont(AppTheme.F_SMALL); l.setForeground(color); p.add(l);
    }

    private void addWorkflowStep(JPanel p, String label, Color color) {
        JLabel l = new JLabel(" " + label + " ");
        l.setFont(AppTheme.F_BADGE); l.setForeground(Color.WHITE); l.setBackground(color);
        l.setOpaque(true); l.setBorder(new EmptyBorder(3,8,3,8)); p.add(l);
    }

    private void addArrow(JPanel p) {
        JLabel l = new JLabel("→"); l.setFont(AppTheme.F_BODY); l.setForeground(AppTheme.TEXT_GRAY); p.add(l);
    }

    private void addSeparator(JPanel p) {
        JLabel l = new JLabel("  |  "); l.setFont(AppTheme.F_BODY); l.setForeground(AppTheme.TEXT_GRAY); p.add(l);
    }

    private void showSuccess(String msg) {
        JOptionPane.showMessageDialog(this, "✓  " + msg, "Succès", JOptionPane.INFORMATION_MESSAGE);
    }
    private void showErreur(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Erreur", JOptionPane.WARNING_MESSAGE);
    }
    private boolean confirmer(String msg) {
        return JOptionPane.showConfirmDialog(this, msg, "Confirmation",
            JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }
}
