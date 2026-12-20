package edu.se432.lrs.search;

public class FacultyCriterion implements SearchCriterion {
    private final Integer facultyId;

    public FacultyCriterion(Integer facultyId) {
        this.facultyId = facultyId;
    }

    @Override
    public boolean isActive() {
        return facultyId != null;
    }

    @Override
    public void apply(SqlWhereBuilder where) {
        if (isActive()) {
            where.and("faculty_id = ?", facultyId);
        }
    }
}