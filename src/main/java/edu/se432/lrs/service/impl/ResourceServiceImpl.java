package edu.se432.lrs.service.impl;

import edu.se432.lrs.dao.OrgDao;
import edu.se432.lrs.dao.ReservationDao;
import edu.se432.lrs.dao.ResourceDao;
import edu.se432.lrs.dao.TrainingDao;
import edu.se432.lrs.db.Tx;
import edu.se432.lrs.exception.ConflictException;
import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.exception.NotFoundException;
import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.factory.ResourceFactory;
import edu.se432.lrs.factory.ResourceFactoryProvider;
import edu.se432.lrs.model.Department;
import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;
import edu.se432.lrs.security.AccessPolicy;
import edu.se432.lrs.service.ResourceService;
import edu.se432.lrs.storage.ImageStorage;
import jakarta.servlet.http.Part;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Resource management. Rules followed here:
 * <ul>
 *   <li>exactly one transaction per public method; DAOs only receive the connection;</li>
 *   <li>a LAB_ADMIN only touches resources of the department they manage; anything else is
 *       reported as NotFound so ids cannot be probed (A.8);</li>
 *   <li>image files are written before the transaction and deleted again if it fails, and an
 *       old image is deleted only after the new one is committed, so a file and the database
 *       never disagree.</li>
 * </ul>
 */
public class ResourceServiceImpl implements ResourceService {

    static final int PAGE_SIZE = 20;

    private final Tx tx;
    private final ResourceDao resources;
    private final TrainingDao training;
    private final OrgDao orgs;
    private final ReservationDao reservations;
    private final ImageStorage images;

    public ResourceServiceImpl(Tx tx, ResourceDao resources, TrainingDao training, OrgDao orgs,
                               ReservationDao reservations, ImageStorage images) {
        this.tx = tx;
        this.resources = resources;
        this.training = training;
        this.orgs = orgs;
        this.reservations = reservations;
        this.images = images;
    }

    // ------------------------------------------------------------------ write

    @Override
    public Resource create(SessionUser actor, Map<String, String> params, Part image) {
        requireManager(actor);
        ResourceFactory factory = ResourceFactoryProvider.forType(params.get("type"));
        Validated v = validate(factory, params, image);
        Resource r = v.resource();
        try {
            return tx.inTransaction(c -> {
                applyDepartmentAndCategory(c, actor, r);
                r.setStatus(ResourceStatus.AVAILABLE);
                r.setCreatedBy(actor.getId());
                r.setImagePath(v.storedImage());
                long id = resources.insert(c, r);
                return resources.findById(c, id).orElseThrow(() -> new NotFoundException("Resource"));
            });
        } catch (RuntimeException e) {
            images.delete(v.storedImage());           // the row was not saved, so neither is the file
            throw friendly(e);
        }
    }

    @Override
    public Resource update(SessionUser actor, long id, Map<String, String> params, Part image) {
        requireManager(actor);
        Resource existing = tx.readOnly(c -> managed(c, actor, id, false));
        ResourceFactory factory = ResourceFactoryProvider.forType(existing.getType());   // type never changes
        Validated v = validate(factory, params, image);
        Resource r = v.resource();
        r.setId(id);
        String oldImage;
        try {
            oldImage = tx.inTransaction(c -> {
                Resource locked = managed(c, actor, id, true);
                applyDepartmentAndCategory(c, actor, r);
                resources.update(c, r);
                if (v.storedImage() != null) {
                    resources.updateImagePath(c, id, v.storedImage());
                }
                return locked.getImagePath();
            });
        } catch (RuntimeException e) {
            images.delete(v.storedImage());
            throw friendly(e);
        }
        if (v.storedImage() != null) {
            images.delete(oldImage);                  // only after the new path is committed
        }
        return getById(id);
    }

    @Override
    public void delete(SessionUser actor, long id) {
        requireManager(actor);
        String imagePath = tx.inTransaction(c -> {
            Resource r = managed(c, actor, id, true);    // lock first (A.8 locking order)
            if (reservations.countActiveFuture(c, id, LocalDateTime.now()) > 0) {
                throw new ConflictException("HAS_ACTIVE_RESERVATIONS",
                        "This resource has upcoming reservations. Cancel them or deactivate the resource instead.");
            }
            resources.delete(c, id);
            return r.getImagePath();
        });
        images.delete(imagePath);
    }

    @Override
    public void changeStatus(SessionUser actor, long id, ResourceStatus status) {
        requireManager(actor);
        if (status == null) {
            throw new ValidationException("status", "Choose a status.");
        }
        tx.inTransaction(c -> {
            managed(c, actor, id, true);
            resources.updateStatus(c, id, status);   // existing reservations are not touched
            return null;
        });
    }

    // ------------------------------------------------------------------ read

    @Override
    public Resource getById(long id) {
        return tx.readOnly(c -> resources.findById(c, id)).orElseThrow(() -> new NotFoundException("Resource"));
    }

    @Override
    public Resource getForUser(SessionUser user, long id) {
        return tx.readOnly(c -> {
            Resource r = resources.findById(c, id).orElseThrow(() -> new NotFoundException("Resource"));
            boolean trained = r.isRequiresTraining() && training.exists(c, user.getId(), id);
            if (!AccessPolicy.canView(user, r, trained)) {
                throw new NotFoundException("Resource");
            }
            return r;
        });
    }

    @Override
    public Page<Resource> listManaged(SessionUser actor, ResourceType type, ResourceStatus status, String q, int page) {
        requireManager(actor);
        Integer scope = AccessPolicy.managedScope(actor);
        return tx.readOnly(c -> resources.findForManagement(c, scope, type, status, q, Math.max(1, page), PAGE_SIZE));
    }

    @Override
    public Path imageFor(SessionUser user, long id) {
        Resource r = getForUser(user, id);
        if (r.getImagePath() == null) {
            throw new NotFoundException("Image");
        }
        Path p = images.resolve(r.getImagePath());
        if (!Files.isRegularFile(p)) {
            throw new NotFoundException("Image");
        }
        return p;
    }

    // ------------------------------------------------------------------ helpers

    /** The form values turned into an object, plus the stored image name (or null). */
    private record Validated(Resource resource, String storedImage) {
    }

    /**
     * Runs the factory and the image check, and reports ALL problems in one ValidationException,
     * so the user sees every mistake at once.
     */
    private Validated validate(ResourceFactory factory, Map<String, String> params, Part image) {
        Map<String, String> errors = new LinkedHashMap<>();
        Resource r = null;
        try {
            r = factory.fromForm(params);
        } catch (ValidationException e) {
            errors.putAll(e.getFieldErrors());
        }
        String stored = null;
        if (image != null && image.getSize() > 0) {
            try {
                stored = images.store(image);
            } catch (ValidationException e) {
                errors.putAll(e.getFieldErrors());
            }
        }
        if (!errors.isEmpty()) {
            images.delete(stored);
            throw new ValidationException(errors);
        }
        return new Validated(r, stored);
    }

    /** Department must exist and be manageable by the actor; faculty comes from it; category must fit the type. */
    private void applyDepartmentAndCategory(Connection c, SessionUser actor, Resource r) throws SQLException {
        Department d = orgs.findDepartment(c, r.getDepartmentId())
                .orElseThrow(() -> new ValidationException("departmentId", "Choose a department."));
        if (!AccessPolicy.canManageDepartment(actor, d.getId())) {
            throw new ForbiddenException("You can only manage resources of your own department.");
        }
        r.setFacultyId(d.getFacultyId());
        if (r.getCategoryId() != null && !resources.categoryMatchesType(c, r.getCategoryId(), r.getType())) {
            throw new ValidationException("categoryId", "Choose a category of this resource type.");
        }
    }

    /** Loads (and optionally locks) a resource the actor manages; anything else is NotFound. */
    private Resource managed(Connection c, SessionUser actor, long id, boolean lock) throws SQLException {
        return (lock ? resources.lockForUpdate(c, id) : resources.findById(c, id))
                .filter(r -> AccessPolicy.canManageResource(actor, r))
                .orElseThrow(() -> new NotFoundException("Resource"));
    }

    private static void requireManager(SessionUser actor) {
        if (actor == null || !actor.hasRole(Role.LAB_ADMIN, Role.SYS_ADMIN)) {
            throw new ForbiddenException("Only administrators can manage resources.");
        }
    }

    /** The only unique value a resource form can repeat is the equipment serial number. */
    private static RuntimeException friendly(RuntimeException e) {
        if (e instanceof ConflictException ce && "DUPLICATE".equals(ce.getCode())) {
            return new ConflictException("DUPLICATE", "Another equipment already uses this serial number.");
        }
        return e;
    }
}
