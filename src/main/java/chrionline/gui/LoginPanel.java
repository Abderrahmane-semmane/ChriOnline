package chrionline.gui;

import chrionline.dao.UtilisateurDAO;
import chrionline.model.Utilisateur;
import chrionline.service.UtilisateurService;
import chrionline.util.SessionManager;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;

public class LoginPanel extends JPanel {

    private final MainWindow mainWindow;
    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private final UtilisateurService utilisateurService = new UtilisateurService();

    private JTextField    emailLogin;
    private JPasswordField mdpLogin;
    private JTextField    nomReg, emailReg, adresseReg;
    private JPasswordField mdpReg;
    private JLabel statusLabel;
    private JTabbedPane tabs;

    public LoginPanel(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
        setLayout(new BorderLayout());
        setBackground(AppTheme.BG_PAGE);
        buildUI();
    }

    private void buildUI() {
        // ── Bande haute orange ─────────────────────────────────────────────
        JPanel topBand = new JPanel(new GridBagLayout());
        topBand.setBackground(AppTheme.BG_HEADER);
        topBand.setPreferredSize(new Dimension(0, 90));

        JLabel logo = new JLabel("🛒  ChriOnline");
        logo.setFont(AppTheme.F_LOGO);
        logo.setForeground(Color.WHITE);
        JLabel tagline = new JLabel("Votre boutique en ligne — livraison rapide");
        tagline.setFont(AppTheme.F_SMALL);
        tagline.setForeground(new Color(0xFFD4BB));

        JPanel logoPanel = new JPanel();
        logoPanel.setLayout(new BoxLayout(logoPanel, BoxLayout.Y_AXIS));
        logoPanel.setBackground(AppTheme.BG_HEADER);
        logoPanel.add(logo); logoPanel.add(Box.createVerticalStrut(3)); logoPanel.add(tagline);
        topBand.add(logoPanel);
        add(topBand, BorderLayout.NORTH);

        // ── Carte centrale ─────────────────────────────────────────────────
        JPanel center = new JPanel(new GridBagLayout());
        center.setBackground(AppTheme.BG_PAGE);

        JPanel card = new JPanel(new BorderLayout(0, 16));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(AppTheme.CARD_BORDER, 1, true),
            new EmptyBorder(28, 32, 28, 32)
        ));
        card.setPreferredSize(new Dimension(420, 480));

        // Bienvenue
        JLabel welcome = new JLabel("Bienvenue !", SwingConstants.CENTER);
        welcome.setFont(new Font("Segoe UI", Font.BOLD, 22));
        welcome.setForeground(AppTheme.SECONDARY);
        card.add(welcome, BorderLayout.NORTH);

        // Onglets
        tabs = new JTabbedPane();
        UIManager.put("TabbedPane.selected",     AppTheme.PRIMARY_LIGHT);
        UIManager.put("TabbedPane.selectedForeground", AppTheme.PRIMARY);
        tabs.setFont(AppTheme.F_BTN);
        tabs.setBackground(Color.WHITE);
        tabs.addTab("  Connexion  ",    buildConnexionTab());
        tabs.addTab("  Inscription  ",  buildInscriptionTab());
        card.add(tabs, BorderLayout.CENTER);

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(AppTheme.F_SMALL);
        card.add(statusLabel, BorderLayout.SOUTH);

        center.add(card);
        add(center, BorderLayout.CENTER);

        // ── Bande basse ────────────────────────────────────────────────────
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER));
        footer.setBackground(AppTheme.BG_PAGE);
        footer.setBorder(new EmptyBorder(0, 0, 12, 0));
        JLabel foot = new JLabel("UAE-ENSATé 2026 — Département GI-Mod. SSI-AT");
        foot.setFont(AppTheme.F_SMALL);
        foot.setForeground(AppTheme.TEXT_GRAY);
        footer.add(foot);
        add(footer, BorderLayout.SOUTH);
    }

    private JPanel buildConnexionTab() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(16, 8, 8, 8));

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(5, 0, 5, 0);
        g.gridx = 0; g.weightx = 1;

        emailLogin = AppTheme.field(22);
        mdpLogin   = AppTheme.passField(22);

        g.gridy = 0; p.add(AppTheme.label("📧  Adresse email"), g);
        g.gridy = 1; p.add(emailLogin, g);
        g.gridy = 2; p.add(AppTheme.label("🔒  Mot de passe"), g);
        g.gridy = 3; p.add(mdpLogin, g);

        JButton btn = AppTheme.btnPrimary("Se connecter →");
        btn.setPreferredSize(new Dimension(340, 44));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.gridy = 4; g.insets = new Insets(16, 0, 4, 0);
        p.add(btn, g);

        btn.addActionListener(e -> handleConnexion());
        mdpLogin.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) { if (e.getKeyCode() == KeyEvent.VK_ENTER) handleConnexion(); }
        });
        return p;
    }

    private JPanel buildInscriptionTab() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(12, 8, 8, 8));

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(4, 0, 4, 0);
        g.gridx = 0; g.weightx = 1;

        nomReg = AppTheme.field(22); emailReg = AppTheme.field(22);
        adresseReg = AppTheme.field(22); mdpReg = AppTheme.passField(22);

        String[][] rows = {{"👤  Nom complet",""},{"","nom"},{"📧  Email",""},{"","email"},
                           {"🏠  Adresse",""},{"","adresse"},{"🔒  Mot de passe",""},{"","mdp"}};
        int row = 0;
        for (String[] item : rows) {
            g.gridy = row++;
            if (item[1].isEmpty()) { p.add(AppTheme.label(item[0]), g); }
            else {
                JComponent f = switch(item[1]) {
                    case "nom" -> nomReg; case "email" -> emailReg;
                    case "adresse" -> adresseReg; default -> mdpReg;
                };
                p.add(f, g);
            }
        }

        JButton btn = AppTheme.btnSuccess("Créer mon compte →");
        btn.setPreferredSize(new Dimension(340, 44));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.gridy = row; g.insets = new Insets(12, 0, 4, 0);
        p.add(btn, g);
        btn.addActionListener(e -> handleInscription());
        return p;
    }

    private void handleConnexion() {
        String email = emailLogin.getText().trim();
        String mdp   = new String(mdpLogin.getPassword());
        if (email.isEmpty() || mdp.isEmpty()) { showError("Tous les champs sont obligatoires."); return; }
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Utilisateur, Void>() {
            protected Utilisateur doInBackground() { return utilisateurDAO.authentifier(email, mdp); }
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    Utilisateur u = get();
                    if (u != null) { showSuccess("Bienvenue " + u.getNom() + " !"); SessionManager.getInstance().creerSession(u); mainWindow.showMain(u); }
                    else showError("Email ou mot de passe incorrect.");
                } catch (Exception ex) { showError("Erreur de connexion."); }
            }
        }.execute();
    }

    private void handleInscription() {
        Utilisateur u = utilisateurService.inscription(nomReg.getText().trim(), emailReg.getText().trim(), new String(mdpReg.getPassword()), adresseReg.getText().trim());
        if (u == null) { showError("Inscription échouée. Vérifiez vos données."); return; }
        int id = utilisateurDAO.inserer(u);
        if (id > 0) { u.setIdUtilisateur(id); showSuccess("Compte créé ! Connectez-vous."); tabs.setSelectedIndex(0); emailLogin.setText(emailReg.getText().trim()); }
        else showError("Email déjà utilisé.");
    }

    private void showError(String msg)   { statusLabel.setForeground(AppTheme.DANGER);  statusLabel.setText("✗  " + msg); }
    private void showSuccess(String msg) { statusLabel.setForeground(AppTheme.SUCCESS); statusLabel.setText("✓  " + msg); }
}
