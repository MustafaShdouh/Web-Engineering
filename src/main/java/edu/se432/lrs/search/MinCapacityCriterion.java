package edu.se432.lrs.search;

public class MinCapacityCriterion implements SearchCriterion {
    private final Integer minCapacity;

    public MinCapacityCriterion(Integer minCapacity) {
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