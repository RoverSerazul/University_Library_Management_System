package bd.ac.teestauniversity.library.service;

import bd.ac.teestauniversity.library.dao.UserDao;
import bd.ac.teestauniversity.library.model.User;
import org.mindrot.jbcrypt.BCrypt;

import java.util.Optional;

public class AuthService {
    private final UserDao userDao;

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    /**
     * Authenticate user by username and plaintext password.
     * Returns Optional<User> if authentication succeeds.
     */
    public Optional<User> authenticate(String username, String password) {
        Optional<User> maybeUser = userDao.findByUsername(username);
        if (maybeUser.isEmpty()) return Optional.empty();

        User user = maybeUser.get();
        String hash = user.getPasswordHash();
        if (hash == null || hash.isEmpty()) return Optional.empty();

        if (BCrypt.checkpw(password, hash)) {
            return Optional.of(user);
        } else {
            return Optional.empty();
        }
    }
}
