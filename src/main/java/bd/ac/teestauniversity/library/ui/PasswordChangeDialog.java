package bd.ac.teestauniversity.library.ui;

import bd.ac.teestauniversity.library.dao.UserDao;
import bd.ac.teestauniversity.library.model.User;
import org.mindrot.jbcrypt.BCrypt;

import javax.swing.*;
import java.awt.*;

public class PasswordChangeDialog extends JDialog {
    private final User user;
    private final UserDao userDao;
    private boolean changed = false;

    private JPasswordField newPass;
    private JPasswordField confirmPass;
    private JButton changeBtn;

    public PasswordChangeDialog(Frame owner, User user, UserDao userDao) {
        super(owner, "Change Password", true);
        this.user = user;
        this.userDao = userDao;
        init();
    }

    private void init() {
        setSize(420, 200);
        setLocationRelativeTo(getOwner());

        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8,8,8,8);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0;
        p.add(new JLabel("New password:"), gbc);
        gbc.gridx = 1;
        newPass = new JPasswordField(20);
        p.add(newPass, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        p.add(new JLabel("Confirm password:"), gbc);
        gbc.gridx = 1;
        confirmPass = new JPasswordField(20);
        p.add(confirmPass, gbc);

        gbc.gridx = 1; gbc.gridy = 2;
        gbc.anchor = GridBagConstraints.EAST;
        changeBtn = new JButton("Change");
        p.add(changeBtn, gbc);

        setContentPane(p);

        changeBtn.addActionListener(ev -> doChange());
        getRootPane().setDefaultButton(changeBtn);
    }

    private void doChange() {
        String np = new String(newPass.getPassword());
        String cp = new String(confirmPass.getPassword());
        if (np.isEmpty() || cp.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter password in both fields", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (!np.equals(cp)) {
            JOptionPane.showMessageDialog(this, "Passwords do not match", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (np.length() < 8) {
            JOptionPane.showMessageDialog(this, "Password must be at least 8 characters", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String hash = BCrypt.hashpw(np, BCrypt.gensalt(12));
        boolean ok = userDao.updatePasswordByUserId(user.getUserId(), hash);
        if (ok) {
            userDao.setForceChangePassword(user.getUserId(), false);
            JOptionPane.showMessageDialog(this, "Password changed. You may continue.", "Success", JOptionPane.INFORMATION_MESSAGE);
            changed = true;
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, "Failed to change password. Contact librarian.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public boolean isChanged() { return changed; }
}
