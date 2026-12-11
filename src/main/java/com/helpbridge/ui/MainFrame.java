package com.helpbridge.ui;

import com.helpbridge.model.UserAccount;
import com.helpbridge.ui.workarea.WorkAreaFactory;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** The window shown after login: a header with the user's identity and the role-specific work area. */
public class MainFrame extends JFrame {

    private final UserAccount user;
    private final JLabel nameLabel = new JLabel();

    public MainFrame(UserAccount user) {
        super("HelpBridge - " + user.getRole().label());
        this.user = user;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 700));
        setSize(1320, 820);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Ui.BG);
        root.add(header(), BorderLayout.NORTH);
        root.add(WorkAreaFactory.create(user, this::updateHeader), BorderLayout.CENTER);
        setContentPane(root);
        updateHeader();
    }

    private JPanel header() {
        JPanel bar = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(0, 0, Ui.PRIMARY_DARK, getWidth(), 0, Ui.PRIMARY));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        bar.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        JLabel app = new JLabel("HelpBridge");
        app.setFont(Ui.font(Font.BOLD, 20f));
        app.setForeground(Color.WHITE);
        JLabel tag = new JLabel("IT support ecosystem  ·  " + user.getEnterpriseName());
        tag.setFont(Ui.font(Font.PLAIN, 12f));
        tag.setForeground(new Color(0xC9D8EA));
        brand.add(app);
        brand.add(tag);
        bar.add(brand, BorderLayout.WEST);

        JPanel who = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 4));
        who.setOpaque(false);
        nameLabel.setForeground(Color.WHITE);
        nameLabel.setFont(Ui.font(Font.PLAIN, 13f));
        JButton logout = Ui.secondary("Log out");
        logout.addActionListener(e -> logout());
        who.add(nameLabel);
        who.add(Box.createHorizontalStrut(4));
        who.add(logout);
        bar.add(who, BorderLayout.EAST);
        return bar;
    }

    private void updateHeader() {
        nameLabel.setText("<html><div style='text-align:right'><b>" + Ui.html(user.getFullName()).replace("<html>", "").replace("</html>", "")
                + "</b><br><span style='color:#C9D8EA'>" + user.getRole().label() + " · "
                + Ui.html(user.getOrganizationName()).replace("<html>", "").replace("</html>", "") + "</span></div></html>");
    }

    private void logout() {
        if (Ui.confirm(this, "Log out of HelpBridge?")) {
            dispose();
            new LoginFrame().setVisible(true);
        }
    }
}
