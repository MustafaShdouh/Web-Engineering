package edu.se432.lrs.factory;

import edu.se432.lrs.model.ComputerWorkstation;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceType;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/** Creates {@link ComputerWorkstation} objects. */
public class ComputerWorkstationFactory extends ResourceFactory {

    @Override
    protected Resource createResource() {
        return new ComputerWorkstation();
    }

    @Override
    public ResourceType getType() {
        return ResourceType.COMPUTER_WORKSTATION;
    }

    @Override
    protected void fillSpecific(Resource r, Map<String, String> p, Map<String, String> errors) {
        ComputerWorkstation cw = (ComputerWorkstation) r;
        cw.setSpecifications(text(p, errors, "specifications", 2, 2000, true));
        cw.setInstalledSoftware(text(p, errors, "installedSoftware", 2, 2000, true));
        cw.setOperatingSystem(text(p, errors, "operatingSystem", 2, 60, true));
    }

    @Override
    protected void mapSpecific(Resource r, ResultSet rs) throws SQLException {
        ComputerWorkstation cw = (ComputerWorkstation) r;
        cw.setSpecifications(rs.getString("specifications"));
        cw.setInstalledSoftware(rs.getString("installed_software"));
        cw.setOperatingSystem(rs.getString("operating_system"));
    }

    @Override
    protected void formSpecific(Resource r, Map<String, String> f) {
        ComputerWorkstation cw = (ComputerWorkstation) r;
        f.put("specifications", cw.getSpecifications());
        f.put("installedSoftware", cw.getInstalledSoftware());
        f.put("operatingSystem", cw.getOperatingSystem());
    }

    @Override
    protected String specificTable() {
        return "computer_workstation";
    }

    @Override
    protected List<String> specificColumns() {
        return List.of("specifications", "installed_software", "operating_system");
    }

    @Override
    public int bindSpecific(PreparedStatement ps, int i, Resource r) throws SQLException {
        ComputerWorkstation cw = (ComputerWorkstation) r;
        ps.setString(i++, cw.getSpecifications());
        ps.setString(i++, cw.getInstalledSoftware());
        ps.setString(i++, cw.getOperatingSystem());
        return i;
    }
}
