package edu.se432.lrs.model;

import java.io.Serializable;

/** The logged-in user, stored in the HttpSession under "currentUser". Immutable snapshot. */
public final class SessionUser implements Serializable {

    private static final long serialVersionUID = 1L;

    private final long id;
    private final String fullName;
    private final String email;
    private final Role role;
    private final int facultyId;
    private final int departmentId;
    private final Integer managedDepartmentId;

    public SessionUser(long id, String fullName, String email, Role role,
                       int facultyId, int departmentId, Integer managedDepartmentId) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.facultyId = facultyId;
        this.departmentId = departmentId;
        this.managedDepartmentId = managedDepartmentId;
    }

    public static SessionUser from(User u) {
        return new SessionUser(u.getId(), u.getFullName(), u.getEmail(), u.getRole(),
                u.getFacultyId(), u.getDepartmentId(), u.getManagedDepartmentId());
    }

    /** True if the user's role is one of the given roles. */
    public boolean hasRole(Role... roles) {
        for (Role r : roles) {
            if (r == role) {
                return true;
            }
        }
        return false;
    }

    public long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    public int getFacultyId() {
        return facultyId;
    }

    public int getDepartmentId() {
        return departmentId;
    }

    public Integer getManagedDepartmentId() {
        return managedDepartmentId;
    }
}
