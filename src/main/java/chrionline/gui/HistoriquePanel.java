package chrionline.gui;

import chrionline.dao.*;
import chrionline.model.*;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.List;

public class HistoriquePanel extends JPanel {

    private final Utilisateur utilisateur;
    private final CommandeDAO commandeDAO = new CommandeDAO();
    private final PaiementDAO paiementDAO = new PaiementDAO();

    public HistoriquePanel(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
        setLayout(new BorderLayout());
        setBackground(AppTheme.BG_PAGE);
        buildUI();
    }

    private void buildUI() {
        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(AppTheme.BG_HEADER);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));
        JLabel title = new JLabel("📦  Mes Commandes & Paiements");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        JButton refresh = new JButton("↻  Actualiser");
        refresh.setFont(AppTheme.F_BTN); refresh.setBackground(Color.WHITE);
        refresh.setForeground(AppTheme.PRIMARY); refresh.setFocusPainted(false);
        refresh.setBorderPainted(false); refresh.setOpaque(true);
        refresh.setPreferredSize(new Dimension(120, 32));
        refresh.addActionListener(e -> { removeAll(); buildUI(); revalidate(); repaint(); });
        header.add(title,   BorderLayout.WEST);
        header.add(refresh, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Stats cards
        List<Commande> cmds  = commandeDAO.listerParUtilisateur(utilisateur.getIdUtilisateur());
        List<Paiement> pays  = paiementDAO.listerParUtilisateur(utilisateur.getIdUtilisateur());
        double totalPaye = pays.stream().filter(p -> p.getStatutPaiement() == Paiement.StatutPaiement.ACCEPTE).mapToDouble(Paiement::getMontant).sum();

        JPanel stats = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 12));
        stats.setBackground(AppTheme.BG_PAGE);
        stats.add(buildStatCard("Commandes",    String.valueOf(cmds.size()),  "📦", new Color(0xEBF5FF), AppTheme.ACCENT_BLUE));
        stats.add(buildStatCard("Paiements",    String.valueOf(pays.size()),  "💳", new Color(0xFFF0E8), AppTheme.PRIMARY));
        stats.add(buildStatCard("Total dépensé", String.format("%.0f MAD", totalPaye), "💰", new Color(0xEAFAF1), AppTheme.SUCCESS));
        add(stats, BorderLayout.NORTH);

        // Contenu : 2 tableaux côte à côte
        JPanel content = new JPanel(new GridLayout(1, 2, 16, 0));
        content.setBackground(AppTheme.BG_PAGE);
        content.setBorder(new EmptyBorder(0, 16, 16, 16));
        content.add(buildCommandesPanel(cmds));
        content.add(buildPaiementsPanel(pays));

        JPanel north2 = new JPanel(new BorderLayout());
        north2.setBackground(AppTheme.BG_PAGE);
        north2.add(stats,   BorderLayout.NORTH);
        north2.add(content, BorderLayout.CENTER);
        remove(header);
        setLayout(new BorderLayout());
        add(header,  BorderLayout.NORTH);
        add(north2,  BorderLayout.CENTER);
    }

    private JPanel buildStatCard(String label, String value, String icon, Color bg, Color fg) {
        JPanel card = new JPanel(new BorderLayout(10, 0));
        card.setBackground(bg);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(fg, 1, true),
            new EmptyBorder(12, 16, 12, 16)
        ));
        card.setPreferredSize(new Dimension(180, 70));

        JLabel iconL = new JLabel(icon);
        iconL.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 26));

        JPanel info = new JPanel(); info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBackground(bg);
        JLabel val = new JLabel(value); val.setFont(new Font("Segoe UI", Font.BOLD, 20)); val.setForeground(fg);
        JLabel lbl = new JLabel(label); lbl.setFont(AppTheme.F_SMALL); lbl.setForeground(AppTheme.TEXT_GRAY);
        info.add(val); info.add(lbl);

        card.add(iconL, BorderLayout.WEST);
        card.add(info,  BorderLayout.CENTER);
        return card;
    }

    private JPanel buildCommandesPanel(List<Commande> cmds) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createLineBorder(AppTheme.CARD_BORDER, 1, true));

        JPanel hdr = new JPanel(new BorderLayout());
        hdr.setBackground(AppTheme.TABLE_HDR);
        hdr.setBorder(new EmptyBorder(10, 14, 10, 14));
        JLabel t = new JLabel("📋  Commandes"); t.setFont(AppTheme.F_BTN); t.setForeground(Color.WHITE);
        hdr.add(t, BorderLayout.WEST);
        p.add(hdr, BorderLayout.NORTH);

        String[] cols = {"N° Commande","Montant","Statut"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) { public boolean isCellEditable(int r,int c){return false;} };
        for (Commande c : cmds) {
            model.addRow(new Object[]{
                c.getIdCommande().substring(0,8)+"...",
                String.format("%.2f MAD", c.getMontantTotal()),
                c.getStatut().name()
            });
        }

        JTable table = buildTable(model);
        table.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t,v,s,f,r,c);
                setHorizontalAlignment(SwingConstants.CENTER);
                String st = v!=null?v.toString():"";
                setForeground(switch(st){
                    case "VALIDEE" -> AppTheme.SUCCESS; case "ANNULEE" -> AppTheme.DANGER;
                    case "EXPEDIEE" -> AppTheme.PRIMARY; case "LIVREE" -> AppTheme.ACCENT_BLUE;
                    default -> AppTheme.TEXT_GRAY;
                });
                return comp;
            }
        });

        if (cmds.isEmpty()) {
            JLabel empty = AppTheme.labelMuted("Aucune commande.");
            empty.setHorizontalAlignment(SwingConstants.CENTER);
            p.add(empty, BorderLayout.CENTER);
        } else {
            p.add(new JScrollPane(table), BorderLayout.CENTER);
        }
        return p;
    }

    private JPanel buildPaiementsPanel(List<Paiement> pays) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createLineBorder(AppTheme.CARD_BORDER, 1, true));

        JPanel hdr = new JPanel(new BorderLayout());
        hdr.setBackground(AppTheme.TABLE_HDR);
        hdr.setBorder(new EmptyBorder(10, 14, 10, 14));
        JLabel t = new JLabel("💳  Paiements"); t.setFont(AppTheme.F_BTN); t.setForeground(Color.WHITE);
        hdr.add(t, BorderLayout.WEST);
        p.add(hdr, BorderLayout.NORTH);

        String[] cols = {"N° Paiement","Montant","Mode","Statut"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) { public boolean isCellEditable(int r,int c){return false;} };
        for (Paiement pay : pays) {
            model.addRow(new Object[]{
                pay.getIdPaiement().substring(0,8)+"...",
                String.format("%.2f MAD", pay.getMontant()),
                pay.getModePaiement() == Paiement.ModePaiement.CARTE_BANCAIRE ? "Carte" : "Fictif",
                pay.getStatutPaiement().name()
            });
        }

        JTable table = buildTable(model);
        if (pays.isEmpty()) {
            JLabel empty = AppTheme.labelMuted("Aucun paiement.");
            empty.setHorizontalAlignment(SwingConstants.CENTER);
            p.add(empty, BorderLayout.CENTER);
        } else {
            p.add(new JScrollPane(table), BorderLayout.CENTER);
        }
        return p;
    }

    private JTable buildTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setFont(AppTheme.F_BODY); t.setRowHeight(36); t.setShowGrid(false); t.setBackground(Color.WHITE);
        t.getTableHeader().setFont(AppTheme.F_BTN); t.getTableHeader().setBackground(new Color(0xF5F5F5));
        t.getTableHeader().setForeground(AppTheme.SECONDARY); t.getTableHeader().setPreferredSize(new Dimension(0, 32));
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i=0;i<model.getColumnCount();i++) t.getColumnModel().getColumn(i).setCellRenderer(center);
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(tb,v,s,f,r,c);
                if (!s) comp.setBackground(r%2==0 ? Color.WHITE : AppTheme.TABLE_ALT);
                setHorizontalAlignment(SwingConstants.CENTER);
                return comp;
            }
        });
        return t;
    }
}
