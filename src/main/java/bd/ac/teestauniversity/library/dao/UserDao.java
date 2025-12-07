package bd.ac.teestauniversity.library.dao;

import bd.ac.teestauniversity.library.model.User;
import java.util.Optional;

public interface UserDao {
    Optional<User> findByUsername(String username);
    int create(User user);

    // New: update password hash by user id
    boolean updatePasswordByUserId(int userId, String newHash);

    // New: set force_change_password flag for user
    boolean setForceChangePassword(int userId, boolean force);
}
