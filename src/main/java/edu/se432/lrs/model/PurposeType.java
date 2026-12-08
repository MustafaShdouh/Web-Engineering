package edu.se432.lrs.model;

/** Why the resource is reserved. Students: COURSEWORK, RESEARCH. Faculty: RESEARCH, TEACHING. */
public enum PurposeType {
    COURSEWORK("Coursework"), RESEARCH("Research"), TEACHING("Teaching");

    private final String label;

    PurposeType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
