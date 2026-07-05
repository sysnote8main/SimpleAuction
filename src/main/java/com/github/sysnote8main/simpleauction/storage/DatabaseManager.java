package com.github.sysnote8main.simpleauction.storage;

import com.github.sysnote8main.simpleauction.config.PluginConfig;
import com.google.inject.Inject;
import org.bukkit.plugin.Plugin;
import com.google.inject.Singleton;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.sqlobject.SqlObjectPlugin;

import java.util.logging.Logger;

/**
 * HikariCP + Flyway + JDBI の初期化を担当。
 * DB種別 (SQLite/MySQL) を設定で切り替える。
 */
@Singleton
public class DatabaseManager {

    private final Plugin plugin;
    private final PluginConfig config;
    private final Logger logger;
    private HikariDataSource dataSource;
    private Jdbi jdbi;

    @Inject
    public DatabaseManager(Plugin plugin, PluginConfig config, Logger logger) {
        this.plugin = plugin;
        this.config = config;
        this.logger = logger;
    }

    /**
     * データベースを初期化する。
     * onEnable から呼ばれる。
     */
    public void initialize() {
        String dbType = config.getDatabaseType();
        logger.info("Initializing database (type: " + dbType + ")");

        try {
            // 1. HikariCP DataSource
            this.dataSource = createDataSource(dbType);

            // 2. Flyway Migration
            Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration/" + dbType)
                .load()
                .migrate();

            // 3. JDBI
            this.jdbi = Jdbi.create(dataSource);
            this.jdbi.installPlugin(new SqlObjectPlugin());

            logger.info("Database initialized successfully");
        } catch (Exception e) {
            logger.severe("Failed to initialize database: " + e.getMessage());
            throw new RuntimeException("Database initialization failed", e);
        }
    }

    /**
     * データベースをシャットダウンする。
     * onDisable から呼ばれる。
     */
    public void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            logger.info("Database connection closed");
        }
    }

    public Jdbi getJdbi() {
        if (jdbi == null) {
            throw new IllegalStateException("Database not initialized");
        }
        return jdbi;
    }

    private HikariDataSource createDataSource(String dbType) {
        HikariConfig hikariConfig = new HikariConfig();

        if ("mysql".equalsIgnoreCase(dbType)) {
            configureMySQL(hikariConfig);
        } else {
            configureSQLite(hikariConfig);
        }

        hikariConfig.setMaximumPoolSize(10);
        hikariConfig.setMinimumIdle(2);
        hikariConfig.setIdleTimeout(30000);
        hikariConfig.setMaxLifetime(600000);
        hikariConfig.setConnectionTimeout(5000);

        return new HikariDataSource(hikariConfig);
    }

    private void configureSQLite(HikariConfig hikariConfig) {
        String dbPath = plugin.getDataFolder().getAbsolutePath() + "/simpleauction.db";
        hikariConfig.setJdbcUrl("jdbc:sqlite:" + dbPath);
        hikariConfig.setDriverClassName("org.sqlite.JDBC");
        hikariConfig.setConnectionTestQuery("SELECT 1");
        // SQLite writes are serialized — no need for pool > 1 for writes,
        // but reads can benefit from multiple connections
        hikariConfig.setMaximumPoolSize(5);
        hikariConfig.setMinimumIdle(1);
    }

    private void configureMySQL(HikariConfig hikariConfig) {
        PluginConfig.MySQLConfig mysql = config.getMySQLConfig();
        hikariConfig.setJdbcUrl("jdbc:mysql://" + mysql.host() + ":" + mysql.port()
            + "/" + mysql.database() + "?useSSL=false&serverTimezone=UTC");
        hikariConfig.setDriverClassName("com.mysql.cj.jdbc.Driver");
        hikariConfig.setUsername(mysql.user());
        hikariConfig.setPassword(mysql.password());
    }
}
