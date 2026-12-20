package edu.se432.lrs.search;

public class SpecsCriterion implements SearchCriterion {
    private final String specs;

    public SpecsCriterion(String specs) {
        this.specs = specs;
    }

    @Override
    public boolean isActive() {
        return specs != null && !specs.isBlank();
    }

    @Override
    public void apply(SqlWhereBuilder where) {
        if (isActive()) {
            String pattern = "%" + NameCriterion.escapeLike(specs) + "%";
            where.and(
                    "LOWER(CONCAT_WS(' ', specifications, installed_software, operating_system, "
                            + "supported_activities, model, serial_number, usage_instructions, "
                            + "training_notes, facilities, description)) LIKE ? ESCAPE '\\'",
                    pattern
            );
        }
    }
}