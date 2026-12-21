package edu.se432.lrs.search.criteria;

import edu.se432.lrs.search.SearchCriterion;
import edu.se432.lrs.search.SqlWhereBuilder;

import java.util.Locale;

public class NameCriterion implements SearchCriterion {
    private final String name;

    public NameCriterion(String name) {
        this.name = name;
    }

    @Override
    public boolean isActive() {
        return name != null && !name.isBlank();
    }

    @Override
    public void apply(SqlWhereBuilder where) {
        if (isActive()) {
            where.and("lower(name) LIKE ? ESCAPE '\\'", "%" + escapeLike(name) + "%");
        }
    }

    public static String escapeLike(String value) {
        if (value == null) {
            return "";
        }
        return value.trim()
                .toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
