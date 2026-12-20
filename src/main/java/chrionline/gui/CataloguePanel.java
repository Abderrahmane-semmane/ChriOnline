package chrionline.gui;

import chrionline.dao.ProduitDAO;
import chrionline.model.*;
import chrionline.service.PanierService;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;

public class CataloguePanel extends JPanel {

    private final Panier       panier;
    private final PanierService panierService = new PanierService();
    private final ProduitDAO    produitDAO    = new ProduitDAO();
    private final MainWindow    mainWindow;

    private JTextField searchField;
    private JPanel     gridPanel;
    private JLabel     countLabel;

    public CataloguePanel(MainWindow mainWindow, Panier panier) {
        this.mainWindow = mainWindow;
        this.panier     = panier;
        setLayout(new BorderLayout(0, 0));
        setBackground(AppTheme.BG_PAGE);
        buildUI();
        chargerProduits(null, null);
    }

    private void buildUI() {
        // ── Header orange ──────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setBackground(AppTheme.BG_HEADER);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));

        JLabel title = new JLabel("🛍️  Catalogue produits");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);

        // Barre de recherche
        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBar.setBackground(AppTheme.BG_HEADER);

        searchField = new JTextField(22);
        searchField.setFont(AppTheme.F_BODY);
        searchField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.WHITE, 1, true),
            new EmptyBorder(6, 12, 6, 12)
        ));
        searchField.setPreferredSize(new Dimension(280, 36));

        JComboBox<String> catBox = new JComboBox<>(new String[]{
            "Toutes catégories", "Informatique", "Audio", "Peripheriques", "General"
        });
        catBox.setFont(AppTheme.F_BODY);
        catBox.setPreferredSize(new Dimension(170, 36));

        JButton btnSearch = new JButton("🔍  Rechercher");
        btnSearch.setFont(AppTheme.F_BTN);
        btnSearch.setBackground(Color.WHITE);
        btnSearch.setForeground(AppTheme.PRIMARY);
        btnSearch.setFocusPainted(false);
        btnSearch.setBorderPainted(false);
        btnSearch.setOpaque(true);
        btnSearch.setPreferredSize(new Dimension(130, 36));
        btnSearch.setBorder(new EmptyBorder(0, 12, 0, 12));

        searchBar.add(searchField); searchBar.add(catBox); searchBar.add(btnSearch);

        header.add(title,     BorderLayout.NORTH);
        header.add(searchBar, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);

        // Sous-header blanc avec compteur
        JPanel subHeader = new JPanel(new BorderLayout());
        subHeader.setBackground(Color.WHITE);
        subHeader.setBorder(new EmptyBorder(8, 20, 8, 20));
        countLabel = new JLabel("Chargement...");
        countLabel.setFont(AppTheme.F_SMALL);
        countLabel.setForeground(AppTheme.TEXT_GRAY);
        subHeader.add(countLabel, BorderLayout.WEST);

        // Tri
        JComboBox<String> sortBox = new JComboBox<>(new String[]{"Trier par : Défaut","Prix croissant","Prix décroissant","Nom A-Z"});
        sortBox.setFont(AppTheme.F_SMALL);
        sortBox.setPreferredSize(new Dimension(160, 28));
        subHeader.add(sortBox, BorderLayout.EAST);
        add(subHeader, BorderLayout.CENTER); // temp, on remplace après

        // Grille
        gridPanel = new JPanel(new GridLayout(0, 3, 14, 14));
        gridPanel.setBackground(AppTheme.BG_PAGE);
        gridPanel.setBorder(new EmptyBorder(16, 16, 16, 16));

        JScrollPane scroll = new JScrollPane(gridPanel);
        scroll.setBorder(null);
        scroll.setBackground(AppTheme.BG_PAGE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        // Panel central = subHeader + scroll
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.add(subHeader, BorderLayout.NORTH);
        centerPanel.add(scroll,    BorderLayout.CENTER);
        remove(subHeader);
        add(centerPanel, BorderLayout.CENTER);

        // Actions
        btnSearch.addActionListener(e -> {
            String kw  = searchField.getText().trim();
            String cat = catBox.getSelectedIndex() == 0 ? null : (String) catBox.getSelectedItem();
            chargerProduits(kw.isEmpty() ? null : kw, cat);
        });
        searchField.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) { if (e.getKeyCode() == KeyEvent.VK_ENTER) btnSearch.doClick(); }
        });

        sortBox.addActionListener(e -> {
            String sel = (String) sortBox.getSelectedItem();
            java.util.List<Produit> list = produitDAO.listerDisponibles();
            switch (sortBox.getSelectedIndex()) {
                case 1 -> list.sort(java.util.Comparator.comparingDouble(Produit::getPrix));
                case 2 -> list.sort(java.util.Comparator.comparingDouble(Produit::getPrix).reversed());
                case 3 -> list.sort(java.util.Comparator.comparing(Produit::getNom));
            }
            afficherProduits(list);
        });
    }

    public void chargerProduits(String motCle, String categorie) {
        new SwingWorker<List<Produit>, Void>() {
            protected List<Produit> doInBackground() {
                return (motCle == null && categorie == null)
                    ? produitDAO.listerDisponibles()
                    : produitDAO.rechercher(motCle, categorie, 0, 0);
            }
            protected void done() {
                try { List<Produit> p = get(); afficherProduits(p); countLabel.setText(p.size() + " produit(s) trouvé(s)"); }
                catch (Exception ex) { countLabel.setText("Erreur chargement."); }
            }
        }.execute();
    }

    private void afficherProduits(List<Produit> produits) {
        gridPanel.removeAll();
        if (produits.isEmpty()) {
            gridPanel.setLayout(new GridBagLayout());
            JLabel e = AppTheme.labelMuted("Aucun produit trouvé.");
            e.setFont(AppTheme.F_HEADING); gridPanel.add(e);
        } else {
            gridPanel.setLayout(new GridLayout(0, 3, 14, 14));
            for (Produit p : produits) gridPanel.add(buildCard(p));
        }
        gridPanel.revalidate(); gridPanel.repaint();
    }

    private JPanel buildCard(Produit p) {
        JPanel card = new JPanel(new BorderLayout(0, 0));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createLineBorder(AppTheme.CARD_BORDER, 1, true));

        // Zone icône colorée en haut
        String icon = switch (p.getCategorie().toLowerCase()) {
            case "informatique"  -> "💻";
            case "audio"         -> "🎧";
            case "peripheriques" -> "🖱️";
            default              -> "📦";
        };
        Color iconBg = switch (p.getCategorie().toLowerCase()) {
            case "informatique"  -> new Color(0xEBF5FF);
            case "audio"         -> new Color(0xFFF0F0);
            case "peripheriques" -> new Color(0xF0FFF0);
            default              -> AppTheme.PRIMARY_LIGHT;
        };

        JPanel iconPanel = new JPanel(new GridBagLayout());
        iconPanel.setBackground(iconBg);
        iconPanel.setPreferredSize(new Dimension(0, 80));
        JLabel iconLabel = new JLabel(icon);
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 36));
        iconPanel.add(iconLabel);

        // Badge catégorie
        JPanel catBadge = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        catBadge.setBackground(iconBg);
        JLabel cat = new JLabel(p.getCategorie());
        cat.setFont(AppTheme.F_BADGE);
        cat.setForeground(AppTheme.TEXT_GRAY);
        catBadge.add(cat);

        JPanel topSection = new JPanel(new BorderLayout());
        topSection.setBackground(iconBg);
        topSection.add(iconPanel,  BorderLayout.CENTER);
        topSection.add(catBadge,   BorderLayout.SOUTH);

        // Zone info
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBackground(Color.WHITE);
        info.setBorder(new EmptyBorder(10, 12, 8, 12));

        JLabel nom = new JLabel("<html><b>" + p.getNom() + "</b></html>");
        nom.setFont(AppTheme.F_HEADING);
        nom.setForeground(AppTheme.SECONDARY);

        JLabel desc = new JLabel("<html><div style='width:145px;color:#7F8C8D;font-size:11px;'>" + p.getDescription() + "</div></html>");

        JLabel prix = new JLabel(String.format("%.2f MAD", p.getPrix()));
        prix.setFont(AppTheme.F_PRICE);
        prix.setForeground(AppTheme.PRIMARY);

        JPanel stockPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        stockPanel.setBackground(Color.WHITE);
        Color stockColor = p.getStock() > 5 ? AppTheme.SUCCESS : AppTheme.WARNING;
        String stockText = p.getStock() > 5 ? "✓ En stock (" + p.getStock() + ")" : "⚠ Limité (" + p.getStock() + ")";
        JLabel stock = new JLabel(stockText);
        stock.setFont(AppTheme.F_SMALL); stock.setForeground(stockColor);
        stockPanel.add(stock);

        info.add(nom);
        info.add(Box.createVerticalStrut(4));
        info.add(desc);
        info.add(Box.createVerticalStrut(8));
        info.add(prix);
        info.add(stockPanel);

        // Zone bouton bas
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        bottom.setBackground(new Color(0xFAFAFA));
        bottom.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.CARD_BORDER));

        SpinnerNumberModel model = new SpinnerNumberModel(1, 1, p.getStock(), 1);
        JSpinner spinner = new JSpinner(model);
        spinner.setPreferredSize(new Dimension(58, 32));
        spinner.setFont(AppTheme.F_BODY);

        JButton btn = AppTheme.btnPrimary("+ Panier");
        btn.setPreferredSize(new Dimension(100, 32));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));

        btn.addActionListener(e -> {
            if (panierService.ajouterProduit(panier, p, (int) spinner.getValue())) {
                mainWindow.refreshPanierBadge();
                // Toast discret
                showToast(p.getNom() + " ajouté !");
            } else {
                JOptionPane.showMessageDialog(this, "Stock insuffisant.", "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        });

        bottom.add(spinner); bottom.add(btn);

        card.add(topSection, BorderLayout.NORTH);
        card.add(info,       BorderLayout.CENTER);
        card.add(bottom,     BorderLayout.SOUTH);

        // Hover
        card.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                card.setBorder(BorderFactory.createLineBorder(AppTheme.PRIMARY, 2, true));
            }
            public void mouseExited(MouseEvent e) {
                card.setBorder(BorderFactory.createLineBorder(AppTheme.CARD_BORDER, 1, true));
            }
        });
        return card;
    }

    private void showToast(String msg) {
        JDialog toast = new JDialog();
        toast.setUndecorated(true);
        toast.setBackground(new Color(0, 0, 0, 0));
        JLabel l = new JLabel("  ✓  " + msg + "  ");
        l.setFont(AppTheme.F_BTN); l.setForeground(Color.WHITE);
        l.setBackground(AppTheme.SUCCESS); l.setOpaque(true);
        l.setBorder(new EmptyBorder(8, 14, 8, 14));
        toast.add(l); toast.pack();
        // Positionner en bas à droite de la fenêtre parente
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w != null) {
            toast.setLocation(w.getX() + w.getWidth() - toast.getWidth() - 20,
                              w.getY() + w.getHeight() - toast.getHeight() - 40);
        }
        toast.setVisible(true);
        new Timer(2000, e -> toast.dispose()) {{ setRepeats(false); start(); }};
    }
}
