package chrionline.gui.admin;

import chrionline.gui.AppTheme;
import chrionline.model.Produit;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Dialogue d'ajout/modification de produit — Admin ChriOnline
 */
public class ProduitDialog extends JDialog {

    private final Produit existant;
    private Produit       result = null;

    private JTextField   tfNom, tfDesc, tfPrix, tfStock;
    private JComboBox<String> cbCategorie;

    public ProduitDialog(Window parent, Produit existant) {
        super((Frame) null, existant == null ? "Ajouter un produit" : "Modifier le produit", true);
        this.existant = existant;
        buildUI();
        setSize(460, 420);
        setLocationRelativeTo(parent);
        setResizable(false);
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(AppTheme.BG_PAGE);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(AppTheme.PRIMARY);
        header.setBorder(new EmptyBorder(14, 20, 14, 20));
        JLabel title = new JLabel(existant == null ? "➕  Nouveau produit" : "✏️  Modifier : " + existant.getNom());
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.CENTER);
        root.add(header, BorderLayout.NORTH);

        // Formulaire
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(new EmptyBorder(20, 24, 12, 24));

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(5, 0, 5, 0);
        g.gridx = 0; g.weightx = 1;

        tfNom       = AppTheme.field(20);
        tfDesc      = AppTheme.field(20);
        tfPrix      = AppTheme.field(8);
        tfStock     = AppTheme.field(6);
        cbCategorie = new JComboBox<>(new String[]{
            "Informatique", "Audio", "Peripheriques", "General",
            "Bureautique", "Gaming", "Reseau", "Stockage"
        });
        cbCategorie.setFont(AppTheme.F_BODY);
        cbCategorie.setPreferredSize(new Dimension(200, 36));

        // Pré-remplir si modification
        if (existant != null) {
            tfNom.setText(existant.getNom());
            tfDesc.setText(existant.getDescription());
            tfPrix.setText(String.valueOf(existant.getPrix()));
            tfStock.setText(String.valueOf(existant.getStock()));
            cbCategorie.setSelectedItem(existant.getCategorie());
        }

        int row = 0;
        for (String[] item : new String[][]{
            {"Nom du produit","nom"}, {"Description","desc"},
            {"Prix (MAD)","prix"},   {"Stock","stock"}, {"Catégorie","cat"}
        }) {
            g.gridy = row++;
            form.add(AppTheme.label(item[0]), g);
            g.gridy = row++;
            form.add(switch(item[1]) {
                case "nom"   -> tfNom;
                case "desc"  -> tfDesc;
                case "prix"  -> tfPrix;
                case "stock" -> tfStock;
                default      -> cbCategorie;
            }, g);
        }

        root.add(form, BorderLayout.CENTER);

        // Boutons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        btnPanel.setBackground(Color.WHITE);
        btnPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, AppTheme.CARD_BORDER));

        JButton btnAnnuler   = AppTheme.btnOutline("Annuler");
        JButton btnConfirmer = AppTheme.btnPrimary(existant == null ? "Ajouter" : "Enregistrer");
        btnConfirmer.setPreferredSize(new Dimension(130, 38));

        btnPanel.add(btnAnnuler);
        btnPanel.add(btnConfirmer);
        root.add(btnPanel, BorderLayout.SOUTH);

        btnAnnuler.addActionListener(e -> dispose());
        btnConfirmer.addActionListener(e -> valider());

        setContentPane(root);
    }

    private void valider() {
        String nom  = tfNom.getText().trim();
        String desc = tfDesc.getText().trim();
        String prixStr  = tfPrix.getText().trim();
        String stockStr = tfStock.getText().trim();
        String cat  = (String) cbCategorie.getSelectedItem();

        if (nom.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Le nom est obligatoire.");
            return;
        }

        double prix; int stock;
        try { prix = Double.parseDouble(prixStr); if (prix <= 0) throw new Exception(); }
        catch (Exception e) { JOptionPane.showMessageDialog(this, "Prix invalide (nombre positif)."); return; }

        try { stock = Integer.parseInt(stockStr); if (stock < 0) throw new Exception(); }
        catch (Exception e) { JOptionPane.showMessageDialog(this, "Stock invalide (entier >= 0)."); return; }

        int id = existant != null ? existant.getIdProduit() : 0;
        result = new Produit(id, nom, desc, prix, stock, cat);
        dispose();
    }

    public Produit getProduit() { return result; }
}
