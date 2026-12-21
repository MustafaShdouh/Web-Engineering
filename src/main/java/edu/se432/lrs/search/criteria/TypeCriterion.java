package edu.se432.lrs.search.criteria;

import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.search.SearchCriterion;
import edu.se432.lrs.search.SqlWhereBuilder;

public class TypeCriterion implements SearchCriterion {
    private final ResourceType type;

    public TypeCriterion(ResourceType type) {
        this.type = type;
    }

    @Override
    public boolean isActive() {
        return type != null;
    }

    @Override
    public void apply(SqlWhereBuilder where) {
        if (isActive()) {
            where.and("type = ?", type);
        }
    }
}