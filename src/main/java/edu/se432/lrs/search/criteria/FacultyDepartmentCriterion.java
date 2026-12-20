package edu.se432.lrs.search.criteria;

import edu.se432.lrs.search.SearchCriterion;
import edu.se432.lrs.search.SqlWhereBuilder;

public class FacultyDepartmentCriterion implements SearchCriterion {
    private final Integer facultyId;
    private final Integer departmentId;

    public FacultyDepartmentCriterion(Integer facultyId, Integer departmentId) {
        this.facultyId = facultyId;
        this.departmentId = departmentId;
    }

    @Override
    public boolean isActive() {
        return departmentId != null || facultyId != null;
    }

    @Override
    public void apply(SqlWhereBuilder where) {
        if (departmentId != null) {
            where.and("department_id = ?", departmentId);
        } else if (facultyId != null) {
            where.and("faculty_id = ?", facultyId);
        }
    }
}