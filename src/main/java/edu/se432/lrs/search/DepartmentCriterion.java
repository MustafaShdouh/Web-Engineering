package edu.se432.lrs.search;

public class DepartmentCriterion implements SearchCriterion {
    private final Integer departmentId;

    public DepartmentCriterion(Integer departmentId) {
        this.departmentId = departmentId;
    }

    @Override
    public boolean isActive() {
        return departmentId != null;
    }

    @Override
    public void apply(SqlWhereBuilder where) {
        if (isActive()) {
            where.and("department_id = ?", departmentId);
        }
    }
}