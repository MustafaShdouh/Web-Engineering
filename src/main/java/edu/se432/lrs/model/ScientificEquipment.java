package edu.se432.lrs.model;

import java.util.LinkedHashMap;

/** A scientific equipment resource (course spec section 4). */
public class ScientificEquipment extends Resource {

    private String model;
    private String serialNumber;
    private String usageInstructions;
    private boolean requiresTraining;
    private String trainingNotes;

    @Override
    public ResourceType getType() {
        return ResourceType.SCIENTIFIC_EQUIPMENT;
    }

    @Override
    public LinkedHashMap<String, String> getSpecificAttributes() {
        LinkedHashMap<String, String> m = new LinkedHashMap<>();
        m.put("Equipment model", model);
        m.put("Serial number", serialNumber);
        m.put("Usage instructions", usageInstructions);
        m.put("Required training", requiresTraining ? "Yes" : "No");
        return m;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public String getUsageInstructions() {
        return usageInstructions;
    }

    public void setUsageInstructions(String usageInstructions) {
        this.usageInstructions = usageInstructions;
    }

    @Override
    public boolean isRequiresTraining() {
        return requiresTraining;
    }

    public void setRequiresTraining(boolean requiresTraining) {
        this.requiresTraining = requiresTraining;
    }

    public String getTrainingNotes() {
        return trainingNotes;
    }

    public void setTrainingNotes(String trainingNotes) {
        this.trainingNotes = trainingNotes;
    }
}
