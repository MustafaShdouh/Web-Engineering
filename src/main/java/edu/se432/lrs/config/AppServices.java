package edu.se432.lrs.config;

import edu.se432.lrs.service.AuthService;
import edu.se432.lrs.service.AvailabilityService;
import edu.se432.lrs.service.CategoryService;
import edu.se432.lrs.service.MaintenanceService;
import edu.se432.lrs.service.OrgService;
import edu.se432.lrs.service.ReservationService;
import edu.se432.lrs.service.ResourceSearchService;
import edu.se432.lrs.service.ResourceService;
import edu.se432.lrs.service.SettingsService;
import edu.se432.lrs.service.StatisticsService;
import edu.se432.lrs.service.TrainingService;
import edu.se432.lrs.service.UserService;
import edu.se432.lrs.storage.ImageStorage;
import jakarta.servlet.ServletContext;

/**
 * Every service of the application, built once by {@link AppContextListener} and kept in the
 * ServletContext. Servlets call {@code AppServices.from(getServletContext())} in init().
 * SHARED HOOK: edit only inside the block of your own slice.
 */
public final class AppServices {

    public static final String ATTRIBUTE = "app";

    // ==== S1 BEGIN ====
    AuthService auth;
    UserService users;
    OrgService orgs;
    SettingsService settings;

    public AuthService auth() {
        return auth;
    }

    public UserService users() {
        return users;
    }

    public OrgService orgs() {
        return orgs;
    }

    public SettingsService settings() {
        return settings;
    }
    // ==== S1 END ====

    // ==== S2 BEGIN ====
    ResourceService resources;
    CategoryService categories;
    TrainingService training;
    StatisticsService statistics;
    ImageStorage images;

    public ResourceService resources() {
        return resources;
    }

    public CategoryService categories() {
        return categories;
    }

    public TrainingService training() {
        return training;
    }

    public StatisticsService statistics() {
        return statistics;
    }

    public ImageStorage images() {
        return images;
    }
    // ==== S2 END ====

    // ==== S3 BEGIN ====
    ResourceSearchService search;
    AvailabilityService availability;
    MaintenanceService maintenance;

    public ResourceSearchService search() {
        return search;
    }

    public AvailabilityService availability() {
        return availability;
    }

    public MaintenanceService maintenance() {
        return maintenance;
    }
    // ==== S3 END ====

    // ==== S4 BEGIN ====
    ReservationService reservations;

    public ReservationService reservations() {
        return reservations;
    }
    // ==== S4 END ====

    /** Only AppContextListener creates it. */
    AppServices() {
    }

    public static AppServices from(ServletContext ctx) {
        return (AppServices) ctx.getAttribute(ATTRIBUTE);
    }
}
