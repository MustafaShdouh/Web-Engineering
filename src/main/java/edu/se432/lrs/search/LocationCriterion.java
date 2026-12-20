package edu.se432.lrs.search;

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
            where.and("LOWER(location) LIKE ? ESCAPE '\\'", "%" + NameCriterion.escapeLike(location) + "%");
        }
    }
}