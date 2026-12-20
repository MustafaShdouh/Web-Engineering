package edu.se432.lrs.search;

import edu.se432.lrs.model.ResourceStatus;

public class StatusCriterion implements SearchCriterion {
    private final ResourceStatus status;

    public StatusCriterion(ResourceStatus status) {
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