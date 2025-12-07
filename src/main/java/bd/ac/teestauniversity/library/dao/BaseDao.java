package bd.ac.teestauniversity.library.dao;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

public abstract class BaseDao {

    protected final DataSource ds;

    protected BaseDao(DataSource ds) {
        this.ds = ds;
    }

    protected Connection getConnection() {
        try {
            return ds.getConnection();
        } catch (SQLException e) {
            throw new DaoException("Failed to get DB connection", e);
        }
    }
}
