package com.sysnote8.simpleauction.infrastructure.persistence

import com.sysnote8.simpleauction.infrastructure.adapter.config.PluginConfigAdapter
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.bukkit.plugin.Plugin
import org.flywaydb.core.Flyway
import org.jdbi.v3.core.Jdbi
import org.jdbi.v3.sqlobject.SqlObjectPlugin
import java.io.File
import java.util.logging.Logger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DatabaseManager
    @Inject
    constructor(
        private val plugin: Plugin,
        private val config: PluginConfigAdapter,
        private val logger: Logger,
    ) {
        private var dataSource: HikariDataSource? = null
        private var jdbi: Jdbi? = null

        fun initialize() {
            val dbType = config.getDatabaseType()
            logger.info("Initializing database (type: $dbType)")

            try {
                dataSource = createDataSource(dbType)

                Flyway
                    .configure()
                    .dataSource(dataSource)
                    .locations("classpath:db/migration/$dbType")
                    .load()
                    .migrate()

                jdbi = Jdbi.create(dataSource)
                jdbi?.installPlugin(SqlObjectPlugin())

                logger.info("Database initialized successfully")
            } catch (e: Exception) {
                logger.severe("Failed to initialize database: ${e.message}")
                throw RuntimeException("Database initialization failed", e)
            }
        }

        fun shutdown() {
            dataSource?.let {
                if (!it.isClosed) {
                    it.close()
                    logger.info("Database connection closed")
                }
            }
        }

        fun getJdbi(): Jdbi = jdbi ?: throw IllegalStateException("Database not initialized")

        private fun createDataSource(dbType: String): HikariDataSource {
            val hikariConfig = HikariConfig()

            if (dbType.equals("mysql", ignoreCase = true)) {
                configureMySQL(hikariConfig)
            } else {
                configureSQLite(hikariConfig)
            }

            return HikariDataSource(hikariConfig)
        }

        private fun configureSQLite(hikariConfig: HikariConfig) {
            val dbFile = File(plugin.dataFolder, "database.db")
            if (!dbFile.exists()) {
                plugin.dataFolder.mkdirs()
                dbFile.createNewFile()
            }

            hikariConfig.jdbcUrl = "jdbc:sqlite:${dbFile.absolutePath}"
            hikariConfig.driverClassName = "org.sqlite.JDBC"
            hikariConfig.maximumPoolSize = 1
        }

        private fun configureMySQL(hikariConfig: HikariConfig) {
            val mysql = config.getMySQLConfig()
            hikariConfig.jdbcUrl = "jdbc:mysql://${mysql.host}:${mysql.port}/${mysql.database}?useSSL=false&serverTimezone=UTC"
            hikariConfig.driverClassName = "com.mysql.cj.jdbc.Driver"
            hikariConfig.username = mysql.user
            hikariConfig.password = mysql.password
        }
    }
