package bd.ac.teestauniversity.library.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import bd.ac.teestauniversity.library.config.Config;

import javax.sql.DataSource;

public class DataSourceFactory {
    private static HikariDataSource ds;

    private DataSourceFactory() {}

    public static synchronized DataSource getDataSource() {
        if (ds == null) {
            HikariConfig cfg = new HikariConfig();
            cfg.setJdbcUrl(Config.get("db.url"));
            cfg.setUsername(Config.get("db.user"));
            cfg.setPassword(Config.get("db.password"));
            cfg.setMaximumPoolSize(Integer.parseInt(Config.getOrDefault("db.pool.max", "10")));
            cfg.setMinimumIdle(Integer.parseInt(Config.getOrDefault("db.pool.min", "2")));
            cfg.setPoolName("LibraryHikariPool");
            cfg.addDataSourceProperty("cachePrepStmts", "true");
            cfg.addDataSourceProperty("prepStmtCacheSize", "250");
            cfg.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
            ds = new HikariDataSource(cfg);
        }
        return ds;
    }

    public static synchronized void closeDataSource() {
        if (ds != null && !ds.isClosed()) {
            ds.close();
            ds = null;
        }
    }
}
