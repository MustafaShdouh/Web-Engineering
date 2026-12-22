package edu.se432.lrs.factory;

import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.ScientificEquipment;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/** Creates {@link ScientificEquipment} objects. */
public class ScientificEquipmentFactory extends ResourceFactory {

    @Override
    protected Resource createResource() {
        return new ScientificEquipment();
    }

    @Override
    public ResourceType getType() {
        return ResourceType.SCIENTIFIC_EQUIPMENT;
    }

    @Override
    protected void fillSpecific(Resource r, Map<String, String> p, Map<String, String> errors) {
        ScientificEquipment se = (ScientificEquipment) r;
        se.setModel(text(p, errors, "model", 1, 80, true));
        se.setSerialNumber(text(p, errors, "serialNumber", 1, 80, true));
        se.setUsageInstructions(text(p, errors, "usageInstructions", 2, 4000, true));
        se.setRequiresTraining(checkbox(p, "requiresTraining"));
        se.setTrainingNotes(text(p, errors, "trainingNotes", 0, 2000, false));
    }

    @Override
    protected void mapSpecific(Resource r, ResultSet rs) throws SQLException {
        ScientificEquipment se = (ScientificEquipment) r;
        se.setModel(rs.getString("model"));
        se.setSerialNumber(rs.getString("serial_number"));
        se.setUsageInstructions(rs.getString("usage_instructions"));
        se.setRequiresTraining(rs.getBoolean("requires_training"));
        se.setTrainingNotes(rs.getString("training_notes"));
    }

    @Override
    protected void formSpecific(Resource r, Map<String, String> f) {
        ScientificEquipment se = (ScientificEquipment) r;
        f.put("model", se.getModel());
        f.put("serialNumber", se.getSerialNumber());
        f.put("usageInstructions", se.getUsageInstructions());
        if (se.isRequiresTraining()) {
            f.put("requiresTraining", "on");
        }
        put(f, "trainingNotes", se.getTrainingNotes());
    }

    @Override
    protected String specificTable() {
        return "scientific_equipment";
    }

    @Override
    protected List<String> specificColumns() {
        return List.of("model", "serial_number", "usage_instructions", "requires_training", "training_notes");
    }

    @Override
    public int bindSpecific(PreparedStatement ps, int i, Resource r) throws SQLException {
        ScientificEquipment se = (ScientificEquipment) r;
        ps.setString(i++, se.getModel());
        ps.setString(i++, se.getSerialNumber());
        ps.setString(i++, se.getUsageInstructions());
        ps.setBoolean(i++, se.isRequiresTraining());
        ps.setString(i++, se.getTrainingNotes());
        return i;
    }
}
