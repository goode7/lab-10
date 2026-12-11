package com.helpbridge.ui;

import com.helpbridge.exception.DataAccessException;
import com.helpbridge.exception.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Window;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/** Shared colours, fonts, widgets and message dialogs so every screen looks and behaves the same. */
public final class Ui {

    public static final Color PRIMARY = new Color(0x1F4E79);
    public static final Color PRIMARY_DARK = new Color(0x15385A);
    public static final Color ACCENT = new Color(0x2E86DE);
    public static final Color BG = new Color(0xF3F5F9);
    public static final Color SURFACE = Color.WHITE;
    public static final Color BORDER = new Color(0xDCE2EB);
    public static final Color TEXT = new Color(0x1E2A38);
    public static final Color MUTED = new Color(0x6B7A8C);
    public static final Color SUCCESS = new Color(0x2E7D32);
    public static final Color WARNING = new Color(0xE67E22);
    public static final Color DANGER = new Color(0xC62828);

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("MMM d, yyyy  HH:mm");

    private Ui() {
    }

    /** Uses FlatLaf when it is on the classpath (added by Maven), otherwise Nimbus. */
    /** True when FlatLaf loaded; otherwise Nimbus is used and button colours are adjusted. */
    private static boolean flatLaf;

    public static void installLookAndFeel() {
        try {
            Class.forName("com.formdev.flatlaf.FlatLightLaf").getMethod("setup").invoke(null);
            flatLaf = true;
            UIManager.put("Button.arc", 10);
            UIManager.put("Component.arc", 8);
            UIManager.put("TextComponent.arc", 8);
            UIManager.put("ScrollBar.showButtons", false);
            UIManager.put("TabbedPane.showTabSeparators", true);
            UIManager.put("TabbedPane.selectedBackground", Color.WHITE);
        } catch (ReflectiveOperationException | RuntimeException flatLafMissing) {
            try {
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                        break;
                    }
                }
            } catch (Exception ignored) {
                // keep the default look and feel
            }
        }
        UIManager.put("Table.rowHeight", 30);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.gridColor", BORDER);
    }

    // ------------------------------------------------------------------ text

    public static Font font(int style, float size) {
        Font base = UIManager.getFont("Label.font");
        if (base == null) {
            base = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
        }
        return base.deriveFont(style, size);
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.BOLD, 18f));
        l.setForeground(TEXT);
        return l;
    }

    public static JLabel subtitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(Font.PLAIN, 12.5f));
        l.setForeground(MUTED);
        return l;
    }

    public static String format(LocalDateTime t) {
        return t == null ? "—" : DATE_TIME.format(t);
    }

    public static String money(BigDecimal value) {
        return value == null ? "—" : "$" + value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public static String html(String text) {
        String safe = text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return "<html>" + safe.replace("\n", "<br>") + "</html>";
    }

    // ------------------------------------------------------------------ widgets

    public enum Style { PRIMARY, SECONDARY, DANGER }

    public static JButton button(String text, Style style) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFont(font(Font.BOLD, 12.5f));
        switch (style) {
            case PRIMARY -> {
                // Nimbus lightens custom backgrounds, so it needs a darker shade for readable white text
                b.setBackground(flatLaf ? ACCENT : new Color(0x0B3D78));
                b.setForeground(Color.WHITE);
            }
            case DANGER -> {
                b.setBackground(new Color(0xFDECEA));
                b.setForeground(DANGER);
                // a custom foreground hides the disabled state, so grey the text when disabled
                b.addPropertyChangeListener("enabled", e ->
                        b.setForeground(b.isEnabled() ? DANGER : MUTED));
            }
            default -> {
                // look-and-feel default
            }
        }
        return b;
    }

    public static JButton primary(String text) {
        return button(text, Style.PRIMARY);
    }

    public static JButton secondary(String text) {
        return button(text, Style.SECONDARY);
    }

    public static JTextArea textArea(int rows) {
        JTextArea area = new JTextArea(rows, 30);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(font(Font.PLAIN, 13f));
        return area;
    }

    public static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createLineBorder(BORDER));
        return sp;
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(14, 16, 14, 16));
    }

    public static JPanel card(JComponent content) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(SURFACE);
        p.setBorder(cardBorder());
        p.add(content, BorderLayout.CENTER);
        return p;
    }

    // ------------------------------------------------------------------ messages

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "HelpBridge", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warn(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Please check", JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Something went wrong", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please confirm",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /**
     * Asks for a short text such as a reason or a note.
     * Returns empty when the user cancels. When {@code required}, keeps asking until something is typed.
     */
    public static Optional<String> askText(Component parent, String title, String prompt, boolean required) {
        JTextArea area = textArea(5);
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        JLabel label = new JLabel(html(prompt));
        panel.add(label, BorderLayout.NORTH);
        JScrollPane sp = scroll(area);
        sp.setPreferredSize(new Dimension(420, 120));
        panel.add(sp, BorderLayout.CENTER);
        while (true) {
            SwingUtilities.invokeLater(area::requestFocusInWindow);
            int choice = JOptionPane.showConfirmDialog(parent, panel, title,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return Optional.empty();
            }
            String text = area.getText().trim();
            if (!required || !text.isEmpty()) {
                return Optional.of(text);
            }
            warn(parent, "Please type something before pressing OK.");
        }
    }

    /**
     * Runs a user action and turns any problem into a friendly dialog, so the
     * application never crashes because of bad input or a database issue.
     * Returns true when the action finished without an error.
     */
    public static boolean attempt(Component parent, Runnable action) {
        Window w = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        Cursor old = w == null ? null : w.getCursor();
        try {
            if (w != null) {
                w.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
            }
            action.run();
            return true;
        } catch (ValidationException e) {
            warn(parent, e.getMessage());
        } catch (DataAccessException e) {
            error(parent, e.getMessage());
        } catch (RuntimeException e) {
            e.printStackTrace();
            error(parent, "Unexpected error: " + e.getMessage());
        } finally {
            if (w != null) {
                w.setCursor(old);
            }
        }
        return false;
    }
}
