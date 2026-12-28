package edu.se432.lrs.security;

import edu.se432.lrs.exception.ForbiddenException;
import edu.se432.lrs.model.Reservation;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.Role;
import edu.se432.lrs.model.SessionUser;

/** Who may see, reserve and manage what (Shared Contract A.8). Pure Java, no database. */
public final class AccessPolicy {

    private AccessPolicy() {
    }

    public static boolean canView(SessionUser u, Resource r, boolean hasTraining) {
        boolean inactive = r.getStatus() == ResourceStatus.INACTIVE;
        return switch (u.getRole()) {
            case STUDENT -> !inactive
                    && (r.getFacultyId() == u.getFacultyId() || r.isOpenToAll())
                    && (!r.isRequiresTraining() || hasTraining);
            case FACULTY -> !inactive;
            case LAB_ADMIN -> !inactive || canManageResource(u, r);
            case SYS_ADMIN -> true;
        };
    }

    /** Only students and faculty members book. For a student, canView already includes the training rule. */
    public static boolean canReserve(SessionUser u, Resource r, boolean hasTraining) {
        return u.hasRole(Role.STUDENT, Role.FACULTY)
                && canView(u, r, hasTraining)
                && r.getStatus() == ResourceStatus.AVAILABLE
                && (!r.isRequiresTraining() || hasTraining);
    }

    public static boolean canManageResource(SessionUser u, Resource r) {
        return canManageDepartment(u, r.getDepartmentId());
    }

    public static boolean canManageDepartment(SessionUser u, int departmentId) {
        return switch (u.getRole()) {
            case SYS_ADMIN -> true;
            case LAB_ADMIN -> u.getManagedDepartmentId() != null && u.getManagedDepartmentId() == departmentId;
            case STUDENT, FACULTY -> false;
        };
    }

    /**
     * Department filter of every "manage" list: null (everything) for SYS_ADMIN, the managed department
     * for LAB_ADMIN. Anyone else is refused, because returning null would show them everything.
     */
    public static Integer managedScope(SessionUser u) {
        if (u.hasRole(Role.SYS_ADMIN)) {
            return null;
        }
        if (u.hasRole(Role.LAB_ADMIN) && u.getManagedDepartmentId() != null) {
            return u.getManagedDepartmentId();
        }
        throw new ForbiddenException("You do not manage any department.");
    }

    public static boolean ownsReservation(SessionUser u, Reservation res) {
        return u.getId() == res.getUserId();
    }
}
