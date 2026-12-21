package edu.se432.lrs.search.criteria;

import edu.se432.lrs.search.SearchCriterion;
import edu.se432.lrs.search.SqlWhereBuilder;

public class SpecificationCriterion implements SearchCriterion {
    private final String specs;

    public SpecificationCriterion(String specs) {
        this.specs = specs;
    }

    @Override
    public boolean isActive() {
        return specs != null && !specs.isBlank();
    }

    @Override
    public void apply(SqlWhereBuilder where) {
        if (isActive()) {
            where.and(
                    "lower(CONCAT_WS(' ', specifications, installed_software, operating_system, "
                            + "model, supported_activities, facilities, usage_instructions)) "
                            + "LIKE ? ESCAPE '\\'",
                    "%" + NameCriterion.escapeLike(specs) + "%"
            );
        }
    }
}