package edu.se432.lrs.model;

/** What a user is allowed to do. See AccessPolicy and AuthorizationFilter. */
public enum Role {
    STUDENT("Student"),
    FACULTY("Faculty member"),
    LAB_ADMIN("Laboratory administrator"),
    SYS_ADMIN("System administrator");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
