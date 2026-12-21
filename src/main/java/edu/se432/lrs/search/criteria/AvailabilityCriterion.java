package edu.se432.lrs.search.criteria;

import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.search.SearchCriterion;
import edu.se432.lrs.search.SqlWhereBuilder;

public class AvailabilityCriterion implements SearchCriterion {
    private final ResourceStatus status;

    public AvailabilityCriterion(ResourceStatus status) {
        this.status = status;
    }

    @Override
    public boolean isActive() {
        return status != null;
    }

    @Override
    public void apply(SqlWhereBuilder where) {
        if (isActive()) {
            where.and("status = ?", status);
        }
    }
}