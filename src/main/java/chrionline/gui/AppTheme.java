package chrionline.gui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;

/**
 * Warm Commerce Theme — ChriOnline
 * Orange vif + blanc cassé + accents verts
 */
public class AppTheme {

    // ── Palette Warm Commerce ─────────────────────────────────────────────
    public static final Color PRIMARY      = new Color(0xFF6B35);   // orange principal
    public static final Color PRIMARY_DARK = new Color(0xCC4D1A);   // orange foncé (hover)
    public static final Color PRIMARY_LIGHT= new Color(0xFFF0E8);   // orange très clair (bg)
    public static final Color SECONDARY    = new Color(0x2C3E50);   // gris bleu foncé (texte)
    public static final Color ACCENT_GREEN = new Color(0x27AE60);   // vert succès
    public static final Color ACCENT_BLUE  = new Color(0x2980B9);   // bleu info
    public static final Color BG_PAGE      = new Color(0xFFF8F2);   // fond chaud
    public static final Color BG_CARD      = Color.WHITE;
    public static final Color BG_HEADER    = new Color(0xFF6B35);   // header orange
    public static final Color BG_SIDEBAR   = new Color(0x2C3E50);   // sidebar sombre
    public static final Color BG_SIDEBAR_HOVER = new Color(0x3D5166);
    public static final Color BG_SIDEBAR_ACTIVE= new Color(0xFF6B35);
    public static final Color TEXT_DARK    = new Color(0x1A1A2E);
    public static final Color TEXT_GRAY    = new Color(0x7F8C8D);
    public static final Color TEXT_WHITE   = Color.WHITE;
    public static final Color TEXT_ORANGE  = new Color(0xFF6B35);
    public static final Color BORDER       = new Color(0xFFD4BB);
    public static final Color BORDER_GRAY  = new Color(0xE8E8E8);
    public static final Color SUCCESS      = new Color(0x27AE60);
    public static final Color DANGER       = new Color(0xE74C3C);
    public static final Color WARNING      = new Color(0xF39C12);
    public static final Color TABLE_HDR    = new Color(0xFF6B35);
    public static final Color TABLE_ALT    = new Color(0xFFF8F2);
    public static final Color GOLD         = new Color(0xF1C40F);
    public static final Color CARD_BORDER  = new Color(0xFFE0CC);

    // ── Polices ───────────────────────────────────────────────────────────
    public static final Font F_LOGO    = new Font("Segoe UI", Font.BOLD,  26);
    public static final Font F_TITLE   = new Font("Segoe UI", Font.BOLD,  20);
    public static final Font F_HEADING = new Font("Segoe UI", Font.BOLD,  15);
    public static final Font F_BODY    = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font F_SMALL   = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font F_BTN     = new Font("Segoe UI", Font.BOLD,  13);
    public static final Font F_PRICE   = new Font("Segoe UI", Font.BOLD,  17);
    public static final Font F_NAV     = new Font("Segoe UI", Font.BOLD,  13);
    public static final Font F_MONO    = new Font("Consolas",  Font.PLAIN, 13);
    public static final Font F_BADGE   = new Font("Segoe UI", Font.BOLD,  10);

    // ── Lookfeel ──────────────────────────────────────────────────────────
    public static void applyLook() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {}
        UIManager.put("Panel.background",    BG_PAGE);
        UIManager.put("OptionPane.background", BG_CARD);
        UIManager.put("OptionPane.messageFont", F_BODY);
    }

    // ── Composants ────────────────────────────────────────────────────────

    /** Bouton orange principal */
    public static JButton btnPrimary(String text) {
        JButton b = new JButton(text);
        b.setFont(F_BTN); b.setBackground(PRIMARY); b.setForeground(TEXT_WHITE);
        b.setFocusPainted(false); b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); b.setOpaque(true);
        b.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(PRIMARY_DARK); }
            public void mouseExited(MouseEvent e)  { b.setBackground(PRIMARY); }
            public void mousePressed(MouseEvent e) { b.setBackground(new Color(0xAA3D10)); }
            public void mouseReleased(MouseEvent e){ b.setBackground(PRIMARY_DARK); }
        });
        return b;
    }

    /** Bouton vert succès */
    public static JButton btnSuccess(String text) {
        JButton b = new JButton(text);
        b.setFont(F_BTN); b.setBackground(SUCCESS); b.setForeground(TEXT_WHITE);
        b.setFocusPainted(false); b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); b.setOpaque(true);
        b.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(new Color(0x1E8449)); }
            public void mouseExited(MouseEvent e)  { b.setBackground(SUCCESS); }
        });
        return b;
    }

    /** Bouton contour orange */
    public static JButton btnOutline(String text) {
        JButton b = new JButton(text);
        b.setFont(F_BTN); b.setBackground(BG_CARD); b.setForeground(PRIMARY);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createLineBorder(PRIMARY, 1, true));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(PRIMARY, 1, true),
            BorderFactory.createEmptyBorder(7, 16, 7, 16)
        ));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(PRIMARY_LIGHT); }
            public void mouseExited(MouseEvent e)  { b.setBackground(BG_CARD); }
        });
        return b;
    }

    /** Bouton rouge danger */
    public static JButton btnDanger(String text) {
        JButton b = new JButton(text);
        b.setFont(F_BTN); b.setBackground(DANGER); b.setForeground(TEXT_WHITE);
        b.setFocusPainted(false); b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); b.setOpaque(true);
        b.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        return b;
    }

    /** Champ de texte warm */
    public static JTextField field(int cols) {
        JTextField f = new JTextField(cols);
        f.setFont(F_BODY);
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(7, 12, 7, 12)
        ));
        f.setBackground(Color.WHITE);
        f.setPreferredSize(new Dimension(Math.max(cols * 9, 220), 38));
        f.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                f.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(PRIMARY, 2, true),
                    BorderFactory.createEmptyBorder(6, 11, 6, 11)
                ));
            }
            public void focusLost(FocusEvent e) {
                f.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER, 1, true),
                    BorderFactory.createEmptyBorder(7, 12, 7, 12)
                ));
            }
        });
        return f;
    }

    /** Champ mot de passe */
    public static JPasswordField passField(int cols) {
        JPasswordField f = new JPasswordField(cols);
        f.setFont(F_BODY);
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(7, 12, 7, 12)
        ));
        f.setBackground(Color.WHITE);
        f.setPreferredSize(new Dimension(220, 38));
        f.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                f.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(PRIMARY, 2, true),
                    BorderFactory.createEmptyBorder(6, 11, 6, 11)
                ));
            }
            public void focusLost(FocusEvent e) {
                f.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER, 1, true),
                    BorderFactory.createEmptyBorder(7, 12, 7, 12)
                ));
            }
        });
        return f;
    }

    /** Panneau carte avec ombre simulée */
    public static JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(BG_CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(CARD_BORDER, 1, true),
            BorderFactory.createEmptyBorder(16, 18, 16, 18)
        ));
        return p;
    }

    /** Label titre orange */
    public static JLabel labelTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(F_TITLE); l.setForeground(SECONDARY);
        return l;
    }

    /** Label normal */
    public static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(F_BODY); l.setForeground(TEXT_DARK);
        return l;
    }

    /** Label grisé */
    public static JLabel labelMuted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(F_SMALL); l.setForeground(TEXT_GRAY);
        return l;
    }

    /** Badge pill coloré */
    public static JLabel badge(String text, Color bg, Color fg) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(F_BADGE); l.setForeground(fg); l.setBackground(bg);
        l.setOpaque(true);
        l.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        return l;
    }

    /** Séparateur horizontal orange */
    public static JSeparator separator() {
        JSeparator sep = new JSeparator();
        sep.setForeground(BORDER);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return sep;
    }
}
