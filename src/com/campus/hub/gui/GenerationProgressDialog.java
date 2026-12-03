package com.campus.hub.gui;

import java.awt.BorderLayout;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;

/** Modal dialog with a progress bar and Cancel while the generator runs in the background. */
public final class GenerationProgressDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final JProgressBar bar = new JProgressBar(0, 100);
    private final JButton cancel = new JButton("Cancel");
    private transient Runnable cancelAction = () -> { };

    public GenerationProgressDialog(Window owner, String title) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        bar.setStringPainted(true);
        cancel.addActionListener(e -> onCancel());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                onCancel();
            }
        });
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        p.add(new JLabel("Placing sessions with backtracking search (MRV order, 7 constraints)..."), BorderLayout.NORTH);
        p.add(bar, BorderLayout.CENTER);
        JPanel south = new JPanel();
        south.add(cancel);
        p.add(south, BorderLayout.SOUTH);
        setContentPane(p);
        pack();
        setSize(Math.max(460, getWidth()), getHeight());
        setLocationRelativeTo(owner);
    }

    public void setProgress(int percent) {
        bar.setValue(percent);
    }

    public void setCancelAction(Runnable action) {
        this.cancelAction = action;
    }

    private void onCancel() {
        cancel.setEnabled(false);
        cancel.setText("Cancelling...");
        cancelAction.run();
    }
}
