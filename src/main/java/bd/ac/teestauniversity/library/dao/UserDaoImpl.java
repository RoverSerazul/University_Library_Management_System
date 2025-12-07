package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.User;

import javax.sql.DataSource;
import java.sql.*;
import java.util.Optional;

public class UserDaoImpl extends BaseDao implements UserDao {

    public UserDaoImpl(DataSource ds) {
        super(ds);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        String sql = "SELECT user_id, username, password_hash, full_name, role_id, email, force_change_password "
                + "FROM users WHERE username = ?";

        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User u = new User();
                    u.setUserId(rs.getInt("user_id"));
                    u.setUsername(rs.getString("username"));
                    u.setPasswordHash(rs.getString("password_hash"));
                    u.setFullName(rs.getString("full_name"));
                    u.setRoleId(rs.getInt("role_id"));
                    u.setEmail(rs.getString("email"));
                    // Note: force_change_password available in DB; not stored in User model currently
                    return Optional.of(u);
                }
            }

        } catch (SQLException e) {
            throw new DaoException("Error in findByUsername", e);
        }

        return Optional.empty();
    }

    @Override
    public int create(User user) {
        String sql = "INSERT INTO users (username, password_hash, full_name, role_id, email, force_change_password) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getFullName());
            ps.setInt(4, user.getRoleId());
            ps.setString(5, user.getEmail());
            ps.setBoolean(6, true);

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DaoException("Insert failed, no rows affected.");
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }

            return -1;

        } catch (SQLException e) {
            throw new DaoException("Error creating user", e);
        }
    }

    @Override
    public boolean updatePasswordByUserId(int userId, String newHash) {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, newHash);
            ps.setInt(2, userId);
            int updated = ps.executeUpdate();
            return updated > 0;
        } catch (SQLException e) {
            throw new DaoException("Error updating password", e);
        }
    }

    @Override
    public boolean setForceChangePassword(int userId, boolean force) {
        String sql = "UPDATE users SET force_change_password = ? WHERE user_id = ?";
        try (Connection c = getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBoolean(1, force);
            ps.setInt(2, userId);
            int updated = ps.executeUpdate();
            return updated > 0;
        } catch (SQLException e) {
            throw new DaoException("Error updating force_change_password", e);
        }
    }
}
