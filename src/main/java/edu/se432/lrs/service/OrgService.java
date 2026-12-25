package edu.se432.lrs.service;

import edu.se432.lrs.model.Department;
import edu.se432.lrs.model.Faculty;

import java.util.List;

public interface OrgService {

    List<Faculty> listFaculties();

    /** null = all departments. */
    List<Department> listDepartments(Integer facultyId);

    /** NotFoundException. */
    Department getDepartment(int id);

    /** ValidationException if the name is invalid or already used. */
    Faculty createFaculty(String name);

    void renameFaculty(int id, String name);

    /** ConflictException(IN_USE). */
    void deleteFaculty(int id);

    Department createDepartment(int facultyId, String name);

    /** ConflictException(IN_USE) when moving a department that has users or resources to another faculty. */
    void updateDepartment(int id, int facultyId, String name);

    /** ConflictException(IN_USE). */
    void deleteDepartment(int id);
}
