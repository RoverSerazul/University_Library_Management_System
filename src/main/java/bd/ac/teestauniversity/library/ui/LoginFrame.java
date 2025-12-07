package bd.ac.teestauniversity.library.ui;

import bd.ac.teestauniversity.library.dao.UserDao;
import bd.ac.teestauniversity.library.dao.UserDaoImpl;
import bd.ac.teestauniversity.library.model.User;
import bd.ac.teestauniversity.library.service.AuthService;
import bd.ac.teestauniversity.library.util.DataSourceFactory;
import com.formdev.flatlaf.FlatLightLaf;
import org.mindrot.jbcrypt.BCrypt;

import javax.sql.DataSource;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.Optional;

public class LoginFrame extends JFrame {
    private final AuthService authService;
    private final UserDao userDao;

    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginBtn;

    public LoginFrame(DataSource ds) {
        super("Teesta University Library — Login");

        this.userDao = new UserDaoImpl(ds);
        this.authService = new AuthService(userDao);

        initUI();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 240);
        setLocationRelativeTo(null);
    }

    private void initUI() {
        try { UIManager.setLookAndFeel(new FlatLightLaf()); } catch (Exception ignored) {}
        JPanel root = new JPanel(new BorderLayout(10,10));
        root.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6,6,6,6);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0;
        form.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1;
        usernameField = new JTextField(20);
        form.add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        form.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        passwordField = new JPasswordField(20);
        form.add(passwordField, gbc);

        gbc.gridx = 1; gbc.gridy = 2;
        gbc.anchor = GridBagConstraints.EAST;
        loginBtn = new JButton("Login");
        form.add(loginBtn, gbc);

        root.add(form, BorderLayout.CENTER);

        JLabel info = new JLabel("<html><small>Contact librarian for account creation. Default admin must be inserted in DB.</small></html>");
        root.add(info, BorderLayout.SOUTH);

        setContentPane(root);

        loginBtn.addActionListener(this::onLogin);
        getRootPane().setDefaultButton(loginBtn);
    }

    private void onLogin(ActionEvent ev) {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter username and password", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Optional<User> maybe = authService.authenticate(username, password);
        if (maybe.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Invalid username or password", "Login failed", JOptionPane.ERROR_MESSAGE);
            return;
        }

        User user = maybe.get();

        // Check force_change_password
        boolean forceChange = checkForceChange(user.getUserId());
        if (forceChange) {
            PasswordChangeDialog pd = new PasswordChangeDialog(this, user, userDao);
            pd.setVisible(true);
            if (!pd.isChanged()) {
                // if user closed without changing, require change to proceed
                JOptionPane.showMessageDialog(this, "You must change your password before proceeding.", "Password required", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        // open dashboard
        DashboardFrame dash = new DashboardFrame(user, userDao);
        dash.setVisible(true);
        this.dispose();
    }

    private boolean checkForceChange(int userId) {
        // Query DB for force_change_password flag
        String sql = "SELECT force_change_password FROM users WHERE user_id = ?";
        try (var c = DataSourceFactory.getDataSource().getConnection();
             var ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return rs.getBoolean("force_change_password");
            }
        } catch (Exception ex) {
            // ignore and assume false (but log normally)
            ex.printStackTrace();
        }
        return false;
    }

    // Allow running LoginFrame directly for quick test
    public static void showDefault() {
        DataSource ds = DataSourceFactory.getDataSource();
        SwingUtilities.invokeLater(() -> {
            LoginFrame lf = new LoginFrame(ds);
            lf.setVisible(true);
        });
    }
}
