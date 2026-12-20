package chrionline.gui;

import chrionline.dao.UtilisateurDAO;
import chrionline.model.Utilisateur;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;

/**
 * Panneau Profil modifiable — ChriOnline
 */
public class ProfilPanel extends JPanel {

    private final Utilisateur    utilisateur;
    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();

    private JTextField tfNom, tfAdresse;
    private JLabel     statusLabel;

    public ProfilPanel(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
        setLayout(new GridBagLayout());
        setBackground(AppTheme.BG_PAGE);
        buildUI();
    }

    private void buildUI() {
        JPanel outer = new JPanel(new BorderLayout(0, 16));
        outer.setBackground(AppTheme.BG_PAGE);
        outer.setPreferredSize(new Dimension(600, 500));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(AppTheme.BG_HEADER);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));
        JLabel title = new JLabel("👤  Mon Profil");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.WEST);
        outer.add(header, BorderLayout.NORTH);

        // Carte profil + formulaire
        JPanel content = new JPanel(new GridLayout(1, 2, 16, 0));
        content.setBackground(AppTheme.BG_PAGE);
        content.setBorder(new EmptyBorder(16, 20, 20, 20));

        content.add(buildInfoCard());
        content.add(buildEditCard());
        outer.add(content, BorderLayout.CENTER);

        add(outer);
    }

    private JPanel buildInfoCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(AppTheme.CARD_BORDER, 1, true),
            new EmptyBorder(20, 24, 20, 24)
        ));

        // Avatar
        JPanel av = new JPanel(new GridBagLayout());
        av.setBackground(AppTheme.PRIMARY);
        av.setMaximumSize(new Dimension(72, 72));
        av.setPreferredSize(new Dimension(72, 72));
        av.setBorder(BorderFactory.createLineBorder(AppTheme.PRIMARY_DARK, 2, true));
        av.setAlignmentX(Component.CENTER_ALIGNMENT);
        String ini = utilisateur.getNom().length() >= 2 ? utilisateur.getNom().substring(0,2).toUpperCase() : "??";
        JLabel initL = new JLabel(ini); initL.setFont(new Font("Segoe UI", Font.BOLD, 26)); initL.setForeground(Color.WHITE);
        av.add(initL);

        JLabel nomL = new JLabel(utilisateur.getNom(), SwingConstants.CENTER);
        nomL.setFont(new Font("Segoe UI", Font.BOLD, 18)); nomL.setForeground(AppTheme.SECONDARY);
        nomL.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel emailL = new JLabel(utilisateur.getEmail(), SwingConstants.CENTER);
        emailL.setFont(AppTheme.F_BODY); emailL.setForeground(AppTheme.TEXT_GRAY);
        emailL.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel roleL = new JLabel(utilisateur.getRole().toUpperCase(), SwingConstants.CENTER);
        roleL.setFont(AppTheme.F_BADGE); roleL.setForeground(AppTheme.PRIMARY);
        roleL.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(Box.createVerticalStrut(8));
        card.add(av); card.add(Box.createVerticalStrut(12));
        card.add(nomL); card.add(Box.createVerticalStrut(4));
        card.add(emailL); card.add(Box.createVerticalStrut(6));
        card.add(roleL); card.add(Box.createVerticalStrut(20));

        // Infos
        JPanel sep = new JPanel(); sep.setBackground(AppTheme.CARD_BORDER);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        sep.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(sep); card.add(Box.createVerticalStrut(12));

        String[][] infos = {
            {"ID client",  String.valueOf(utilisateur.getIdUtilisateur())},
            {"Adresse",    utilisateur.getAdresse() != null ? utilisateur.getAdresse() : "—"},
        };
        for (String[] info : infos) {
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setBackground(Color.WHITE);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel k = AppTheme.labelMuted(info[0]); k.setPreferredSize(new Dimension(80, 28));
            JLabel v = AppTheme.label(info[1]); v.setFont(new Font("Segoe UI", Font.BOLD, 13));
            row.add(k, BorderLayout.WEST); row.add(v, BorderLayout.CENTER);
            card.add(row); card.add(Box.createVerticalStrut(4));
        }
        return card;
    }

    private JPanel buildEditCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(AppTheme.CARD_BORDER, 1, true),
            new EmptyBorder(20, 24, 20, 24)
        ));

        JLabel editTitle = new JLabel("✏️  Modifier mes informations");
        editTitle.setFont(AppTheme.F_HEADING); editTitle.setForeground(AppTheme.SECONDARY);
        editTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(editTitle); card.add(Box.createVerticalStrut(16));

        // Nom
        JLabel lNom = AppTheme.label("Nom complet");
        lNom.setAlignmentX(Component.LEFT_ALIGNMENT);
        tfNom = AppTheme.field(18);
        tfNom.setText(utilisateur.getNom());
        tfNom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        tfNom.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Adresse
        JLabel lAddr = AppTheme.label("Adresse de livraison");
        lAddr.setAlignmentX(Component.LEFT_ALIGNMENT);
        tfAdresse = AppTheme.field(18);
        tfAdresse.setText(utilisateur.getAdresse() != null ? utilisateur.getAdresse() : "");
        tfAdresse.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        tfAdresse.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Email (lecture seule)
        JLabel lEmail = AppTheme.labelMuted("Email (non modifiable)");
        lEmail.setAlignmentX(Component.LEFT_ALIGNMENT);
        JTextField tfEmail = AppTheme.field(18);
        tfEmail.setText(utilisateur.getEmail());
        tfEmail.setEditable(false);
        tfEmail.setBackground(new Color(0xF5F5F5));
        tfEmail.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        tfEmail.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(lNom); card.add(Box.createVerticalStrut(4));
        card.add(tfNom); card.add(Box.createVerticalStrut(10));
        card.add(lAddr); card.add(Box.createVerticalStrut(4));
        card.add(tfAdresse); card.add(Box.createVerticalStrut(10));
        card.add(lEmail); card.add(Box.createVerticalStrut(4));
        card.add(tfEmail); card.add(Box.createVerticalStrut(16));

        JButton btnSave = AppTheme.btnPrimary("💾  Enregistrer les modifications");
        btnSave.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btnSave.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(btnSave);

        card.add(Box.createVerticalStrut(8));
        statusLabel = new JLabel(" ");
        statusLabel.setFont(AppTheme.F_SMALL);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(statusLabel);

        btnSave.addActionListener(e -> sauvegarder());
        return card;
    }

    private void sauvegarder() {
        String nom     = tfNom.getText().trim();
        String adresse = tfAdresse.getText().trim();

        if (nom.isEmpty()) {
            statusLabel.setForeground(AppTheme.DANGER);
            statusLabel.setText("✗  Le nom ne peut pas être vide.");
            return;
        }

        utilisateur.setNom(nom);
        utilisateur.setAdresse(adresse);

        // Mettre à jour en DB
        chrionline.db.JsonDB.mettreAJour("utilisateurs", String.valueOf(utilisateur.getIdUtilisateur()), 1, chrionline.db.JsonDB.esc(nom));
        chrionline.db.JsonDB.mettreAJour("utilisateurs", String.valueOf(utilisateur.getIdUtilisateur()), 4, chrionline.db.JsonDB.esc(adresse));
        chrionline.db.JsonDB.viderCache("utilisateurs");

        statusLabel.setForeground(AppTheme.SUCCESS);
        statusLabel.setText("✓  Profil mis à jour avec succès !");
    }
}
