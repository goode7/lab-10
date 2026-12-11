package com.helpbridge.ui.dialogs;

import com.helpbridge.exception.DataAccessException;
import com.helpbridge.exception.ValidationException;
import com.helpbridge.ui.Ui;
import com.helpbridge.ui.components.Form;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;

/**
 * Base class for data-entry dialogs. Subclasses add fields to {@link #form} and implement
 * {@link #save()}. If save() throws a ValidationException the message is shown and the
 * dialog stays open, so the user can correct the input without retyping everything.
 */
public abstract class FormDialog extends JDialog {

    protected final Form form = new Form();
    private final String heading;
    private final String hint;
    private final String okText;
    private boolean saved;

    protected FormDialog(Component parent, String heading, String hint, String okText) {
        super(SwingUtilities.getWindowAncestor(parent), heading, ModalityType.APPLICATION_MODAL);
        this.heading = heading;
        this.hint = hint;
        this.okText = okText;
    }

    /** Validates the fields and writes to the database. Throw ValidationException to keep the dialog open. */
    protected abstract void save();

    /** Builds and shows the dialog. Returns true when the user saved successfully. */
    public boolean showDialog() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Ui.SURFACE);
        root.setBorder(BorderFactory.createEmptyBorder(18, 22, 16, 22));

        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.add(Ui.title(heading));
        if (hint != null) {
            head.add(Box.createVerticalStrut(3));
            head.add(Ui.subtitle(hint));
        }
        root.add(head, BorderLayout.NORTH);
        root.add(form.panel(), BorderLayout.CENTER);

        JButton cancel = Ui.secondary("Cancel");
        JButton ok = Ui.primary(okText);
        cancel.addActionListener(e -> dispose());
        ok.addActionListener(e -> trySave(ok));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(ok);
        root.add(buttons, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(ok);
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(getOwner());
        setVisible(true);
        return saved;
    }

    private void trySave(Component source) {
        try {
            save();
            saved = true;
            dispose();
        } catch (ValidationException e) {
            Ui.warn(source, e.getMessage());
        } catch (DataAccessException e) {
            Ui.error(source, e.getMessage());
        } catch (RuntimeException e) {
            e.printStackTrace();
            Ui.error(source, "Unexpected error: " + e.getMessage());
        }
    }
}
