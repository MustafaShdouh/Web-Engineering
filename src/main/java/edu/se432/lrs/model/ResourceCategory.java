package edu.se432.lrs.model;

/** A category groups resources inside one type, e.g. "Teaching Lab" under Laboratory. */
public class ResourceCategory {

    private int id;
    private ResourceType resourceType;
    private String name;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public ResourceType getResourceType() {
        return resourceType;
    }

    public void setResourceType(ResourceType resourceType) {
        this.resourceType = resourceType;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
