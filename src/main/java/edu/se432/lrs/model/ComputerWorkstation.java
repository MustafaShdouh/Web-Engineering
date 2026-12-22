package edu.se432.lrs.model;

import java.util.LinkedHashMap;

/** A computer workstation resource (course spec section 4). */
public class ComputerWorkstation extends Resource {

    private String specifications;
    private String installedSoftware;
    private String operatingSystem;

    @Override
    public ResourceType getType() {
        return ResourceType.COMPUTER_WORKSTATION;
    }

    @Override
    public LinkedHashMap<String, String> getSpecificAttributes() {
        LinkedHashMap<String, String> m = new LinkedHashMap<>();
        m.put("Computer specifications", specifications);
        m.put("Installed software", installedSoftware);
        m.put("Operating system", operatingSystem);
        return m;
    }

    public String getSpecifications() {
        return specifications;
    }

    public void setSpecifications(String specifications) {
        this.specifications = specifications;
    }

    public String getInstalledSoftware() {
        return installedSoftware;
    }

    public void setInstalledSoftware(String installedSoftware) {
        this.installedSoftware = installedSoftware;
    }

    public String getOperatingSystem() {
        return operatingSystem;
    }

    public void setOperatingSystem(String operatingSystem) {
        this.operatingSystem = operatingSystem;
    }
}
