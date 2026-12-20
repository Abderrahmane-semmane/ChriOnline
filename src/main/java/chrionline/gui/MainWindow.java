package chrionline.gui;

import chrionline.db.DatabaseManager;
import chrionline.model.*;
import chrionline.service.PanierService;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainWindow extends JFrame {

    private CardLayout  cardLayout;
    private JPanel      contentPanel;
    private JButton     panierBtn;
    private Panier      panier;
    private Utilisateur utilisateur;
    private final PanierService panierService = new PanierService();
    private final Map<String, JButton> navBtns = new LinkedHashMap<>();

    public MainWindow() {
        setTitle("ChriOnline — E-Commerce");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);
        DatabaseManager.initialiserBase();
        AppTheme.applyLook();
        showLogin();
        setVisible(true);
    }

    public void showLogin() {
        getContentPane().removeAll();
        setTitle("ChriOnline — Connexion");
        setBackground(AppTheme.BG_PAGE);
        getContentPane().setBackground(AppTheme.BG_PAGE);
        getContentPane().add(new LoginPanel(this));
        revalidate(); repaint();
        setSize(480, 620);
        setLocationRelativeTo(null);
    }

    public void showMain(Utilisateur u) {
        this.utilisateur = u;
        this.panier = panierService.chargerPanier(u.getIdUtilisateur());
        getContentPane().removeAll();
        setTitle("ChriOnline — " + u.getNom());
        setSize(1240, 820);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.add(buildSidebar(), BorderLayout.WEST);

        cardLayout   = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(AppTheme.BG_PAGE);

        contentPanel.add(new CataloguePanel(this, panier), "catalogue");
        contentPanel.add(new PanierPanel(this, utilisateur, panier), "panier");
        contentPanel.add(new HistoriquePanel(utilisateur), "historique");
        contentPanel.add(new ProfilPanel(utilisateur), "profil");
        contentPanel.add(new chrionline.gui.admin.AdminPanel(), "admin");

        root.add(contentPanel, BorderLayout.CENTER);
        getContentPane().add(root);
        switchTo("catalogue");
        revalidate(); repaint();
    }

    private JPanel buildSidebar() {
        JPanel sb = new JPanel();
        sb.setLayout(new BoxLayout(sb, BoxLayout.Y_AXIS));
        sb.setBackground(AppTheme.BG_SIDEBAR);
        sb.setPreferredSize(new Dimension(220, 0));

        // Logo
        JPanel logoZone = new JPanel(new BorderLayout());
        logoZone.setBackground(AppTheme.PRIMARY);
        logoZone.setBorder(new EmptyBorder(18, 18, 18, 18));
        logoZone.setMaximumSize(new Dimension(220, 72));
        JLabel logo = new JLabel("🛒  ChriOnline");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 22));
        logo.setForeground(Color.WHITE);
        JLabel tag = new JLabel("E-Commerce Premium");
        tag.setFont(AppTheme.F_SMALL); tag.setForeground(new Color(0xFFD4BB));
        JPanel lp = new JPanel(); lp.setLayout(new BoxLayout(lp, BoxLayout.Y_AXIS));
        lp.setBackground(AppTheme.PRIMARY);
        lp.add(logo); lp.add(Box.createVerticalStrut(2)); lp.add(tag);
        logoZone.add(lp, BorderLayout.CENTER);
        sb.add(logoZone);

        // User card
        JPanel userCard = new JPanel(new BorderLayout(10, 0));
        userCard.setBackground(new Color(0x3D5166));
        userCard.setBorder(new EmptyBorder(12, 16, 12, 16));
        userCard.setMaximumSize(new Dimension(220, 62));
        JPanel avatar = new JPanel(new GridBagLayout());
        avatar.setBackground(AppTheme.PRIMARY);
        avatar.setPreferredSize(new Dimension(36, 36));
        avatar.setBorder(BorderFactory.createLineBorder(new Color(0xFFD4BB), 1, true));
        String initiales = utilisateur.getNom().length() >= 2 ? utilisateur.getNom().substring(0, 2).toUpperCase() : "??";
        JLabel initL = new JLabel(initiales); initL.setFont(new Font("Segoe UI", Font.BOLD, 13)); initL.setForeground(Color.WHITE);
        avatar.add(initL);
        JPanel info = new JPanel(); info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS)); info.setBackground(new Color(0x3D5166));
        JLabel nom = new JLabel(utilisateur.getNom()); nom.setFont(new Font("Segoe UI", Font.BOLD, 12)); nom.setForeground(Color.WHITE);
        JLabel role = new JLabel(utilisateur.getRole().toUpperCase()); role.setFont(AppTheme.F_BADGE); role.setForeground(AppTheme.GOLD);
        info.add(nom); info.add(role);
        userCard.add(avatar, BorderLayout.WEST);
        userCard.add(info,   BorderLayout.CENTER);
        sb.add(userCard);
        sb.add(Box.createVerticalStrut(12));

        // Section label
        JLabel sectionL = new JLabel("  NAVIGATION");
        sectionL.setFont(new Font("Segoe UI", Font.BOLD, 10));
        sectionL.setForeground(new Color(0x8899AA));
        sectionL.setMaximumSize(new Dimension(220, 24));
        sb.add(sectionL);
        sb.add(Box.createVerticalStrut(4));

        String[][] items = {
            {"catalogue",  "🛍️  Catalogue"},
            {"panier",     "🛒  Mon Panier"},
            {"historique", "📦  Commandes"},
            {"profil",     "👤  Mon Profil"},
        };
        for (String[] item : items) {
            JButton btn = makeNavBtn(item[0], item[1]);
            navBtns.put(item[0], btn);
            if (item[0].equals("panier")) panierBtn = btn;
            sb.add(btn);
            sb.add(Box.createVerticalStrut(2));
        }
        // Admin uniquement
        if ("admin".equals(utilisateur.getRole())) {
            JButton btnAdmin = makeNavBtn("admin", "⚙️  Administration");
            navBtns.put("admin", btnAdmin);
            sb.add(btnAdmin);
            sb.add(Box.createVerticalStrut(2));
        }

        sb.add(Box.createVerticalGlue());

        // Version
        JLabel ver = new JLabel("  v1.0 — UAE-ENSATé 2026");
        ver.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        ver.setForeground(new Color(0x5A6A7A));
        ver.setMaximumSize(new Dimension(220, 20));
        sb.add(ver);

        // Logout
        JButton logout = new JButton("🔒  Déconnexion");
        logout.setFont(AppTheme.F_NAV); logout.setForeground(new Color(0xFFAAAA));
        logout.setBackground(AppTheme.BG_SIDEBAR); logout.setBorderPainted(false);
        logout.setFocusPainted(false); logout.setHorizontalAlignment(SwingConstants.LEFT);
        logout.setMaximumSize(new Dimension(220, 44));
        logout.setBorder(new EmptyBorder(10, 18, 10, 18));
        logout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logout.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) { logout.setBackground(new Color(0x3D5166)); }
            public void mouseExited(java.awt.event.MouseEvent e)  { logout.setBackground(AppTheme.BG_SIDEBAR); }
        });
        logout.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this, "Déconnecter " + utilisateur.getNom() + " ?",
                    "Déconnexion", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) showLogin();
        });
        sb.add(logout);
        sb.add(Box.createVerticalStrut(8));
        return sb;
    }

    private JButton makeNavBtn(String key, String label) {
        JButton b = new JButton(label);
        b.setFont(AppTheme.F_NAV); b.setForeground(new Color(0xCCDDEE));
        b.setBackground(AppTheme.BG_SIDEBAR); b.setBorderPainted(false);
        b.setFocusPainted(false); b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setMaximumSize(new Dimension(220, 46));
        b.setBorder(new EmptyBorder(10, 20, 10, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); b.setOpaque(true);
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) {
                if (!b.getBackground().equals(AppTheme.PRIMARY)) b.setBackground(AppTheme.BG_SIDEBAR_HOVER);
            }
            public void mouseExited(java.awt.event.MouseEvent e) {
                if (!b.getBackground().equals(AppTheme.PRIMARY)) b.setBackground(AppTheme.BG_SIDEBAR);
            }
        });
        b.addActionListener(e -> switchTo(key));
        return b;
    }

    public void switchTo(String panel) {
        cardLayout.show(contentPanel, panel);
        navBtns.forEach((k, btn) -> {
            boolean active = k.equals(panel);
            btn.setBackground(active ? AppTheme.PRIMARY : AppTheme.BG_SIDEBAR);
            btn.setForeground(active ? Color.WHITE : new Color(0xCCDDEE));
        });
        if (panel.equals("panier")) {
            for (Component c : contentPanel.getComponents()) {
                if (c instanceof PanierPanel pp) pp.rafraichir();
            }
        }
        if (panel.equals("historique")) {
            contentPanel.remove(contentPanel.getComponents()[2]);
            contentPanel.add(new HistoriquePanel(utilisateur), "historique", 2);
            cardLayout.show(contentPanel, "historique");
        }
    }

    public void refreshPanierBadge() {
        if (panierBtn == null) return;
        int n = panier.getLignes().stream().mapToInt(LignePanier::getQuantite).sum();
        panierBtn.setText("🛒  Mon Panier" + (n > 0 ? "  [" + n + "]" : ""));
        panierBtn.setForeground(n > 0 ? AppTheme.GOLD : new Color(0xCCDDEE));
    }

    private JPanel buildProfilPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(AppTheme.BG_PAGE);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(AppTheme.CARD_BORDER, 1, true),
            new EmptyBorder(28, 36, 28, 36)
        ));
        card.setPreferredSize(new Dimension(460, 380));

        // Header profil
        JPanel avatarSection = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        avatarSection.setBackground(Color.WHITE);
        avatarSection.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel avatar = new JPanel(new GridBagLayout());
        avatar.setBackground(AppTheme.PRIMARY);
        avatar.setPreferredSize(new Dimension(64, 64));
        avatar.setBorder(BorderFactory.createLineBorder(AppTheme.PRIMARY_DARK, 2, true));
        String ini = utilisateur.getNom().length() >= 2 ? utilisateur.getNom().substring(0, 2).toUpperCase() : "??";
        JLabel initL = new JLabel(ini); initL.setFont(new Font("Segoe UI", Font.BOLD, 24)); initL.setForeground(Color.WHITE);
        avatar.add(initL);

        JPanel nameSection = new JPanel(); nameSection.setLayout(new BoxLayout(nameSection, BoxLayout.Y_AXIS));
        nameSection.setBackground(Color.WHITE);
        JLabel nom = new JLabel(utilisateur.getNom()); nom.setFont(new Font("Segoe UI", Font.BOLD, 20)); nom.setForeground(AppTheme.SECONDARY);
        JLabel email = new JLabel(utilisateur.getEmail()); email.setFont(AppTheme.F_BODY); email.setForeground(AppTheme.TEXT_GRAY);
        JLabel role = AppTheme.badge(utilisateur.getRole().toUpperCase(), AppTheme.PRIMARY_LIGHT, AppTheme.PRIMARY);
        nameSection.add(nom); nameSection.add(email); nameSection.add(Box.createVerticalStrut(4)); nameSection.add(role);

        avatarSection.add(avatar); avatarSection.add(nameSection);
        card.add(avatarSection);
        card.add(Box.createVerticalStrut(24));
        card.add(buildSepLine());
        card.add(Box.createVerticalStrut(16));

        String[][] infos = {
            {"Nom",     utilisateur.getNom()},
            {"Email",   utilisateur.getEmail()},
            {"Adresse", utilisateur.getAdresse() != null ? utilisateur.getAdresse() : "—"},
            {"Rôle",    utilisateur.getRole().toUpperCase()},
            {"ID client", String.valueOf(utilisateur.getIdUtilisateur())},
        };
        for (String[] info : infos) {
            JPanel row = new JPanel(new BorderLayout(16, 0));
            row.setBackground(Color.WHITE); row.setMaximumSize(new Dimension(420, 34));
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel key = AppTheme.labelMuted(info[0]); key.setPreferredSize(new Dimension(90, 28));
            JLabel val = AppTheme.label(info[1]); val.setFont(new Font("Segoe UI", Font.BOLD, 13));
            row.add(key, BorderLayout.WEST); row.add(val, BorderLayout.CENTER);
            card.add(row); card.add(Box.createVerticalStrut(4));
        }

        outer.add(card);
        return outer;
    }

    private JPanel buildSepLine() {
        JPanel p = new JPanel(); p.setBackground(AppTheme.CARD_BORDER);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    public static void launch() { SwingUtilities.invokeLater(MainWindow::new); }
}
