package bd.ac.teestauniversity.library.app;

import bd.ac.teestauniversity.library.dao.*;
import bd.ac.teestauniversity.library.service.AuthService;
import bd.ac.teestauniversity.library.util.DataSourceFactory;

import javax.sql.DataSource;

public class AppLauncher {

    public static void main(String[] args) {

        System.out.println("Starting Library Starter App...");

        DataSource ds = DataSourceFactory.getDataSource();

        // DAOs
        UserDao userDao = new UserDaoImpl(ds);
        BookDao bookDao = new BookDaoImpl(ds);
        MemberDao memberDao = new MemberDaoImpl(ds);

        // Service
        AuthService authService = new AuthService(userDao);

        try {
            int bookCount = bookDao.countAll();
            int memberCount = memberDao.countAll();

            System.out.println("Books count: " + bookCount);
            System.out.println("Members count: " + memberCount);

            System.out.println("Admin user lookup test:");
            var admin = userDao.findByUsername("admin");
            if (admin.isPresent()) {
                System.out.println("Admin found in DB.");
            } else {
                System.out.println("Admin user not found. Create admin later.");
            }
        }
        finally {
            DataSourceFactory.closeDataSource();
            System.out.println("Shutdown.");
        }
    }
}
