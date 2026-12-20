package edu.se432.lrs.search;

import edu.se432.lrs.model.ResourceType;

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