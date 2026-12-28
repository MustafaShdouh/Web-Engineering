package edu.se432.lrs.model;

import java.time.LocalDateTime;

/** An account. Never carries the password hash. The managed department is set only for a LAB_ADMIN. */
public class User {

    private long id;
    private String fullName;
    private String email;
    private String universityId;
    private int facultyId;
    private String facultyName;
    private int departmentId;
    private String departmentName;
    private Role role;
    private UserStatus status;
    private Integer managedDepartmentId;
    private String managedDepartmentName;
    private LocalDateTime createdAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getUniversityId() {
        return universityId;
    }

    public void setUniversityId(String universityId) {
        this.universityId = universityId;
    }

    public int getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(int facultyId) {
        this.facultyId = facultyId;
    }

    public String getFacultyName() {
        return facultyName;
    }

    public void setFacultyName(String facultyName) {
        this.facultyName = facultyName;
    }

    public int getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(int departmentId) {
        this.departmentId = departmentId;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    public Integer getManagedDepartmentId() {
        return managedDepartmentId;
    }

    public void setManagedDepartmentId(Integer managedDepartmentId) {
        this.managedDepartmentId = managedDepartmentId;
    }

    public String getManagedDepartmentName() {
        return managedDepartmentName;
    }

    public void setManagedDepartmentName(String managedDepartmentName) {
        this.managedDepartmentName = managedDepartmentName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
