package edu.se432.lrs.search.criteria;

import edu.se432.lrs.search.SearchCriterion;
import edu.se432.lrs.search.SqlWhereBuilder;

public class LocationCriterion implements SearchCriterion {
    private final String location;

    public LocationCriterion(String location) {
        this.location = location;
    }

    @Override
    public boolean isActive() {
        return location != null && !location.isBlank();
    }

    @Override
    public void apply(SqlWhereBuilder where) {
        if (isActive()) {
            where.and("lower(location) LIKE ? ESCAPE '\\'", "%" + NameCriterion.escapeLike(location) + "%");
        }
    }
}