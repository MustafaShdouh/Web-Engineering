package edu.se432.lrs.search.criteria;

import edu.se432.lrs.search.SearchCriterion;
import edu.se432.lrs.search.SqlWhereBuilder;

public class CapacityCriterion implements SearchCriterion {
    private final Integer minCapacity;

    public CapacityCriterion(Integer minCapacity) {
        this.minCapacity = minCapacity;
    }

    @Override
    public boolean isActive() {
        return minCapacity != null;
    }

    @Override
    public void apply(SqlWhereBuilder where) {
        if (isActive()) {
            where.and("capacity >= ?", minCapacity);
        }
    }
}