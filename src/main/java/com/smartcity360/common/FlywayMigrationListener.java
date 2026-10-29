package com.smartcity360.common;

import jakarta.annotation.Resource;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;

import javax.sql.DataSource;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Automatically initializes and runs Flyway database migrations upon application startup.
 * Deployed as a ServletContextListener to guarantee database schema readiness before
 * JPA EntityManagerFactory or any REST requests are processed.
 */
@WebListener
public class FlywayMigrationListener implements ServletContextListener {

    private static final Logger LOGGER = Logger.getLogger(FlywayMigrationListener.class.getName());

    // Optional Payara Server container-managed JNDI DataSource
    @Resource(lookup = "jdbc/SmartCity360DS")
    private DataSource dataSource;

    private static final String DEFAULT_JDBC_URL =
            "jdbc:mysql://localhost:3306/smartcity360_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_JDBC_USER = "root";
    private static final String DEFAULT_JDBC_PASS = "root";

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        LOGGER.info("==================================================================");
        LOGGER.info(" SmartCity360: Starting automated Flyway database migration...     ");
        LOGGER.info("==================================================================");

        try {
            Flyway flyway;

            if (dataSource != null) {
                LOGGER.info("Flyway: Using Payara Server JNDI DataSource [jdbc/SmartCity360DS]");
                flyway = Flyway.configure()
                        .dataSource(dataSource)
                        .locations("classpath:db/migration")
                        .baselineOnMigrate(true)
                        .load();
            } else {
                String jdbcUrl = System.getProperty("db.url",
                        System.getenv().getOrDefault("DB_URL", DEFAULT_JDBC_URL));
                String jdbcUser = System.getProperty("db.user",
                        System.getenv().getOrDefault("DB_USER", DEFAULT_JDBC_USER));
                String jdbcPass = System.getProperty("db.password",
                        System.getenv().getOrDefault("DB_PASSWORD", DEFAULT_JDBC_PASS));

                LOGGER.log(Level.INFO, "Flyway: Connecting directly to database: {0}", jdbcUrl);
                flyway = Flyway.configure()
                        .dataSource(jdbcUrl, jdbcUser, jdbcPass)
                        .locations("classpath:db/migration")
                        .baselineOnMigrate(true)
                        .load();
            }

            MigrateResult result = flyway.migrate();
            LOGGER.log(Level.INFO, "Flyway: Migrations executed successfully! Count: {0}, Target Schema Version: {1}",
                    new Object[]{result.migrationsExecuted, result.targetSchemaVersion});
            LOGGER.info("SmartCity360: Database schema is up-to-date and ready.");

        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "SmartCity360: Flyway migration failed: " + ex.getMessage(), ex);
            // Allow startup to proceed if local DB server is not yet booted during offline unit testing,
            // or fail-fast depending on environment property
            String failOnError = System.getProperty("flyway.failOnError",
                    System.getenv().getOrDefault("FLYWAY_FAIL_ON_ERROR", "false"));
            if ("true".equalsIgnoreCase(failOnError)) {
                throw new RuntimeException("Database migration failed on startup", ex);
            }
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        LOGGER.info("SmartCity360 application context shut down.");
    }
}
