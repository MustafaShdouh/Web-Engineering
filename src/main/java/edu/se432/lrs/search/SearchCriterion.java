package edu.se432.lrs.search;

public interface SearchCriterion {
    boolean isActive();

    void apply(SqlWhereBuilder where);
}