package com.helpbridge.ui;

import com.helpbridge.exception.DataAccessException;
import com.helpbridge.exception.ValidationException;
import com.helpbridge.model.UserAccount;
import com.helpbridge.service.AuthService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.concurrent.ExecutionException;

/** Sign-in screen. The demo accounts list makes the live demo quick. */
public class LoginFrame extends JFrame {

    private static final String DEMO_PASSWORD = "Pass@123";
    private static final String[][] DEMO_USERS = {
            {"alice.emp", "Employee", "Northwind Retail"},
            {"carol.admin", "Client IT Administrator", "Northwind Retail"},
            {"david.mgr", "Service Desk Manager", "TechServe IT"},
            {"erin.tech", "Technician", "TechServe IT"},
    };

    private final JTextField username = new JTextField(20);
    private final JPasswordField password = new JPasswordField(20);
    private final JLabel message = new JLabel(" ");
    private final JButton signIn = Ui.primary("Sign in");

    public LoginFrame() {
        super("HelpBridge - Sign in");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(940, 600);
        setMinimumSize(new Dimension(860, 560));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(brandPanel());
        root.add(formPanel());
        setContentPane(root);
        getRootPane().setDefaultButton(signIn);
    }

    private JPanel brandPanel() {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(0, 0, Ui.PRIMARY_DARK, getWidth(), getHeight(), Ui.ACCENT));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(70, 48, 40, 40));
        JLabel name = new JLabel("HelpBridge");
        name.setFont(Ui.font(Font.BOLD, 36f));
        name.setForeground(Color.WHITE);
        JLabel tagline = new JLabel("<html>IT support that works across companies.</html>");
        tagline.setFont(Ui.font(Font.PLAIN, 17f));
        tagline.setForeground(new Color(0xE3ECF7));
        p.add(name);
        p.add(Box.createVerticalStrut(10));
        p.add(tagline);
        p.add(Box.createVerticalStrut(36));
        p.add(point("Employees report problems to their own IT department"));
        p.add(point("Client IT escalates to an external service provider"));
        p.add(point("Technicians fix, request parts, and ask for confirmation"));
        p.add(point("Every step is a tracked work request with a full audit trail"));
        p.add(Box.createVerticalGlue());
        JLabel ecosystem = new JLabel("<html><b>Ecosystem</b><br>Northwind Retail Inc. (client)<br>TechServe IT Solutions (provider)</html>");
        ecosystem.setForeground(new Color(0xE3ECF7));
        ecosystem.setFont(Ui.font(Font.PLAIN, 13f));
        p.add(ecosystem);
        return p;
    }

    private static JLabel point(String text) {
        JLabel l = new JLabel("<html>&#10003;&nbsp; " + text + "</html>");
        l.setForeground(Color.WHITE);
        l.setFont(Ui.font(Font.PLAIN, 14f));
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        return l;
    }

    private JPanel formPanel() {
        JPanel p = new JPanel();
        p.setBackground(Ui.SURFACE);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(60, 48, 30, 48));

        JLabel title = Ui.title("Sign in");
        title.setFont(Ui.font(Font.BOLD, 24f));
        p.add(left(title));
        p.add(Box.createVerticalStrut(4));
        p.add(left(Ui.subtitle("Use your HelpBridge account.")));
        p.add(Box.createVerticalStrut(24));
        p.add(left(label("Username")));
        p.add(Box.createVerticalStrut(4));
        p.add(left(field(username)));
        p.add(Box.createVerticalStrut(12));
        p.add(left(label("Password")));
        p.add(Box.createVerticalStrut(4));
        p.add(left(field(password)));
        p.add(Box.createVerticalStrut(10));
        message.setForeground(Ui.DANGER);
        message.setFont(Ui.font(Font.PLAIN, 12.5f));
        p.add(left(message));
        p.add(Box.createVerticalStrut(10));
        signIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        signIn.setPreferredSize(new Dimension(300, 38));
        signIn.addActionListener(e -> login());
        p.add(left(signIn));
        p.add(Box.createVerticalStrut(28));
        p.add(left(label("Demo accounts (click to fill in, password " + DEMO_PASSWORD + ")")));
        p.add(Box.createVerticalStrut(6));
        for (String[] demo : DEMO_USERS) {
            p.add(left(demoRow(demo)));
        }
        p.add(Box.createVerticalGlue());
        return p;
    }

    private JComponent demoRow(String[] demo) {
        JLabel l = new JLabel("<html><b>" + demo[0] + "</b> &nbsp;<span style='color:#6B7A8C'>" + demo[1]
                + " · " + demo[2] + "</span></html>");
        l.setFont(Ui.font(Font.PLAIN, 12.5f));
        l.setForeground(Ui.ACCENT);
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        l.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
        l.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                username.setText(demo[0]);
                password.setText(DEMO_PASSWORD);
                message.setText(" ");
                password.requestFocusInWindow();
            }
        });
        return l;
    }

    private static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Ui.font(Font.BOLD, 12.5f));
        l.setForeground(Ui.TEXT);
        return l;
    }

    private static JComponent field(JComponent f) {
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        f.setPreferredSize(new Dimension(300, 34));
        return f;
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    /** Checks the password on a background thread so the window never freezes. */
    private void login() {
        String user = username.getText();
        String pass = new String(password.getPassword());
        signIn.setEnabled(false);
        message.setForeground(Ui.MUTED);
        message.setText("Signing in...");
        new SwingWorker<UserAccount, Void>() {
            @Override
            protected UserAccount doInBackground() {
                return new AuthService().login(user, pass);
            }

            @Override
            protected void done() {
                signIn.setEnabled(true);
                try {
                    UserAccount account = get();
                    dispose();
                    new MainFrame(account).setVisible(true);
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    message.setForeground(Ui.DANGER);
                    if (cause instanceof ValidationException) {
                        message.setText(cause.getMessage());
                    } else if (cause instanceof DataAccessException) {
                        message.setText("Cannot reach the database.");
                        Ui.error(LoginFrame.this, cause.getMessage());
                    } else {
                        message.setText("Sign-in failed.");
                        Ui.error(LoginFrame.this, "Unexpected error: " + cause);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (RuntimeException ex) {
                    ex.printStackTrace();
                    message.setForeground(Ui.DANGER);
                    message.setText("Could not open your workspace.");
                    Ui.error(LoginFrame.this, "Unexpected error: " + ex.getMessage());
                }
            }
        }.execute();
    }
}
