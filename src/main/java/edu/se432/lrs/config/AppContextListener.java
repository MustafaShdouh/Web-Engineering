package edu.se432.lrs.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import edu.se432.lrs.dao.CategoryDao;
import edu.se432.lrs.dao.MaintenanceDao;
import edu.se432.lrs.dao.OrgDao;
import edu.se432.lrs.dao.ReservationDao;
import edu.se432.lrs.dao.ReservationHistoryDao;
import edu.se432.lrs.dao.ResourceDao;
import edu.se432.lrs.dao.ResourceSearchDao;
import edu.se432.lrs.dao.SettingsDao;
import edu.se432.lrs.dao.StatisticsDao;
import edu.se432.lrs.dao.TrainingDao;
import edu.se432.lrs.dao.UserDao;
import edu.se432.lrs.dao.jdbc.JdbcCategoryDao;
import edu.se432.lrs.dao.jdbc.JdbcMaintenanceDao;
import edu.se432.lrs.dao.jdbc.JdbcOrgDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationDao;
import edu.se432.lrs.dao.jdbc.JdbcReservationHistoryDao;
import edu.se432.lrs.dao.jdbc.JdbcResourceDao;
import edu.se432.lrs.dao.jdbc.JdbcResourceSearchDao;
import edu.se432.lrs.dao.jdbc.JdbcSettingsDao;
import edu.se432.lrs.dao.jdbc.JdbcStatisticsDao;
import edu.se432.lrs.dao.jdbc.JdbcTrainingDao;
import edu.se432.lrs.dao.jdbc.JdbcUserDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.service.impl.AuthServiceImpl;
import edu.se432.lrs.service.impl.AvailabilityServiceImpl;
import edu.se432.lrs.service.impl.CategoryServiceImpl;
import edu.se432.lrs.service.impl.MaintenanceServiceImpl;
import edu.se432.lrs.service.impl.OrgServiceImpl;
import edu.se432.lrs.service.impl.ReservationServiceImpl;
import edu.se432.lrs.service.impl.ResourceSearchServiceImpl;
import edu.se432.lrs.service.impl.ResourceServiceImpl;
import edu.se432.lrs.service.impl.SettingsServiceImpl;
import edu.se432.lrs.service.impl.StatisticsServiceImpl;
import edu.se432.lrs.service.impl.TrainingServiceImpl;
import edu.se432.lrs.service.impl.UserServiceImpl;
import edu.se432.lrs.storage.ImageStorage;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.nio.file.Path;

/**
 * Builds the connection pool, the DAOs and the services once at start-up and closes the pool at shutdown.
 * SHARED HOOK: edit only inside the blocks of your own slice. All DAOs are created first, because
 * services of one slice use DAOs of another.
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    private HikariDataSource dataSource;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        dataSource = createDataSource();
        Tx tx = new Tx(dataSource);
        AppServices app = new AppServices();

        // ---------------------------------------------------------------- DAOs

        // ==== S1 BEGIN ====
        UserDao userDao = new JdbcUserDao();
        OrgDao orgDao = new JdbcOrgDao();
        SettingsDao settingsDao = new JdbcSettingsDao();
        // ==== S1 END ====

        // ==== S2 BEGIN ====
        ResourceDao resourceDao = new JdbcResourceDao();
        CategoryDao categoryDao = new JdbcCategoryDao();
        TrainingDao trainingDao = new JdbcTrainingDao();
        StatisticsDao statisticsDao = new JdbcStatisticsDao();
        // ==== S2 END ====

        // ==== S3 BEGIN ====
        ResourceSearchDao resourceSearchDao = new JdbcResourceSearchDao();
        MaintenanceDao maintenanceDao = new JdbcMaintenanceDao();
        // ==== S3 END ====

        // ==== S4 BEGIN ====
        ReservationDao reservationDao = new JdbcReservationDao();
        ReservationHistoryDao reservationHistoryDao = new JdbcReservationHistoryDao();
        // ==== S4 END ====

        // ------------------------------------------------------------ services

        // ==== S1 BEGIN ====
        app.auth = new AuthServiceImpl(tx, userDao, orgDao);
        app.users = new UserServiceImpl(tx, userDao, orgDao);
        app.orgs = new OrgServiceImpl(tx, orgDao);
        app.settings = new SettingsServiceImpl(tx, settingsDao);
        // ==== S1 END ====

        // ==== S2 BEGIN ====
        app.images = new ImageStorage(Path.of(
                env("LRS_UPLOAD_DIR", System.getProperty("user.home") + "/labres-uploads")));
        app.resources = new ResourceServiceImpl(tx, resourceDao, trainingDao, orgDao, reservationDao, app.images);
        app.categories = new CategoryServiceImpl(tx, categoryDao);
        app.training = new TrainingServiceImpl(tx, trainingDao, resourceDao, userDao);
        app.statistics = new StatisticsServiceImpl(tx, statisticsDao, app.settings);
        // ==== S2 END ====

        // ==== S3 BEGIN ====
        app.search = new ResourceSearchServiceImpl(tx, resourceSearchDao, resourceDao, trainingDao);
        app.availability = new AvailabilityServiceImpl(tx, resourceDao, reservationDao, maintenanceDao,
                trainingDao, app.settings);
        app.maintenance = new MaintenanceServiceImpl(tx, maintenanceDao, resourceDao, reservationDao);
        // ==== S3 END ====

        // ==== S4 BEGIN ====
        app.reservations = new ReservationServiceImpl(tx, reservationDao, reservationHistoryDao, resourceDao,
                maintenanceDao, trainingDao, app.settings);
        // ==== S4 END ====

        event.getServletContext().setAttribute(AppServices.ATTRIBUTE, app);
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    private static HikariDataSource createDataSource() {
        HikariConfig cfg = new HikariConfig();
        cfg.setDriverClassName("org.postgresql.Driver");   // needed inside Tomcat, else "No suitable driver"
        cfg.setJdbcUrl(env("LRS_DB_URL", "jdbc:postgresql://localhost:5432/labres"));
        cfg.setUsername(env("LRS_DB_USER", "labres"));
        cfg.setPassword(env("LRS_DB_PASSWORD", "labres"));
        cfg.setMaximumPoolSize(10);
        cfg.setPoolName("labres");
        return new HikariDataSource(cfg);
    }

    private static String env(String name, String fallback) {
        String v = System.getenv(name);
        return v == null || v.isBlank() ? fallback : v;
    }
}
