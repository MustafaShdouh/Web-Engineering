package edu.se432.lrs.service;

import edu.se432.lrs.model.Page;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.SessionUser;
import jakarta.servlet.http.Part;

import java.nio.file.Path;
import java.util.Map;

/** Resource management (owner S2). "actor" is the logged-in user performing the action. */
public interface ResourceService {

    /** Validation (all field errors together), Forbidden (department outside the actor's scope). */
    Resource create(SessionUser actor, Map<String, String> params, Part image);

    /** image null or empty = keep the current image. The type never changes. */
    Resource update(SessionUser actor, long id, Map<String, String> params, Part image);

    /** Conflict(HAS_ACTIVE_RESERVATIONS) when the resource has upcoming reservations. */
    void delete(SessionUser actor, long id);

    void changeStatus(SessionUser actor, long id, ResourceStatus status);

    /** NotFound; no access check. */
    Resource getById(long id);

    /** NotFound if the user may not view it (never reveals that it exists). */
    Resource getForUser(SessionUser user, long id);

    Page<Resource> listManaged(SessionUser actor, ResourceType type, ResourceStatus status, String q, int page);

    /** NotFound if there is no image or the user may not view the resource. */
    Path imageFor(SessionUser user, long id);
}
