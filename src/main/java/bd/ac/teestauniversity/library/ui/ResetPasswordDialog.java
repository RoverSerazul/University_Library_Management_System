package bd.ac.teestauniversity.library.ui;

import bd.ac.teestauniversity.library.dao.UserDao;
import org.mindrot.jbcrypt.BCrypt;

import javax.swing.*;
import java.awt.*;

public class ResetPasswordDialog extends JDialog {
    private final UserDao userDao;

    private JTextField usernameField;
    private JPasswordField newPassField;
    private JButton resetBtn;

    public ResetPasswordDialog(Frame owner, UserDao userDao) {
        super(owner, "Reset User Password", true);
        this.userDao = userDao;
        init();
    }

    private void init() {
        setSize(480, 220);
        setLocationRelativeTo(getOwner());

        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8,8,8,8);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0;
        p.add(new JLabel("Target username:"), gbc);
        gbc.gridx = 1;
        usernameField = new JTextField(24);
        p.add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        p.add(new JLabel("New temporary password:"), gbc);
        gbc.gridx = 1;
        newPassField = new JPasswordField(24);
        p.add(newPassField, gbc);

        gbc.gridx = 1; gbc.gridy = 2;
        gbc.anchor = GridBagConstraints.EAST;
        resetBtn = new JButton("Reset Password");
        p.add(resetBtn, gbc);

        setContentPane(p);

        resetBtn.addActionListener(ev -> doReset());
    }

    private void doReset() {
        String username = usernameField.getText().trim();
        String newPass = new String(newPassField.getPassword());
        if (username.isEmpty() || newPass.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter both username and password", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (newPass.length() < 6) {
            JOptionPane.showMessageDialog(this, "Password must be at least 6 characters", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Find user by username -> we need userId, but UserDao.findByUsername gives User object
        var maybe = userDao.findByUsername(username);
        if (maybe.isEmpty()) {
            JOptionPane.showMessageDialog(this, "User not found", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        int uid = maybe.get().getUserId();
        String hash = BCrypt.hashpw(newPass, BCrypt.gensalt(12));
        boolean ok = userDao.updatePasswordByUserId(uid, hash);
        if (ok) {
            // set force_change_password true so user must change on next login
            userDao.setForceChangePassword(uid, true);
            JOptionPane.showMessageDialog(this, "Password reset and user must change on next login.", "Success", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, "Failed to reset password", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
