package edu.se432.lrs.search;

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
            where.and("LOWER(name) LIKE ? ESCAPE '\\'", "%" + escapeLike(name) + "%");
        }
    }

    static String escapeLike(String raw) {
        return raw.trim()
                .toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}