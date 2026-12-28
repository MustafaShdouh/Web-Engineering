package edu.se432.lrs.factory;

import edu.se432.lrs.model.Laboratory;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceType;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/** Creates {@link Laboratory} objects. */
public class LaboratoryFactory extends ResourceFactory {

    @Override
    protected Resource createResource() {
        return new Laboratory();
    }

    @Override
    public ResourceType getType() {
        return ResourceType.LABORATORY;
    }

    @Override
    protected boolean isCapacityRequired() {
        return true;
    }

    @Override
    protected void fillSpecific(Resource r, Map<String, String> p, Map<String, String> errors) {
        Laboratory lab = (Laboratory) r;
        lab.setLabNumber(text(p, errors, "labNumber", 1, 20, true));
        lab.setSupervisor(text(p, errors, "supervisor", 2, 120, true));
        Integer workstations = integer(p, errors, "availableWorkstations", 0, true);
        if (workstations != null) {
            lab.setAvailableWorkstations(workstations);
            if (lab.getCapacity() != null && workstations > lab.getCapacity()) {
                errors.put("availableWorkstations", "Cannot be more than the capacity.");
            }
        }
        lab.setSupportedActivities(text(p, errors, "supportedActivities", 2, 2000, true));
    }

    @Override
    protected void mapSpecific(Resource r, ResultSet rs) throws SQLException {
        Laboratory lab = (Laboratory) r;
        lab.setLabNumber(rs.getString("lab_number"));
        lab.setSupervisor(rs.getString("supervisor"));
        lab.setAvailableWorkstations(rs.getInt("available_workstations"));
        lab.setSupportedActivities(rs.getString("supported_activities"));
    }

    @Override
    protected void formSpecific(Resource r, Map<String, String> f) {
        Laboratory lab = (Laboratory) r;
        f.put("labNumber", lab.getLabNumber());
        f.put("supervisor", lab.getSupervisor());
        f.put("availableWorkstations", String.valueOf(lab.getAvailableWorkstations()));
        f.put("supportedActivities", lab.getSupportedActivities());
    }

    @Override
    protected String specificTable() {
        return "laboratory";
    }

    @Override
    protected List<String> specificColumns() {
        return List.of("lab_number", "supervisor", "available_workstations", "supported_activities");
    }

    @Override
    public int bindSpecific(PreparedStatement ps, int i, Resource r) throws SQLException {
        Laboratory lab = (Laboratory) r;
        ps.setString(i++, lab.getLabNumber());
        ps.setString(i++, lab.getSupervisor());
        ps.setInt(i++, lab.getAvailableWorkstations());
        ps.setString(i++, lab.getSupportedActivities());
        return i;
    }
}
