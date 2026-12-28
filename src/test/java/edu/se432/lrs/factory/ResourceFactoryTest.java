package edu.se432.lrs.factory;

import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.ComputerWorkstation;
import edu.se432.lrs.model.Laboratory;
import edu.se432.lrs.model.MeetingRoom;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceStatus;
import edu.se432.lrs.model.ResourceType;
import edu.se432.lrs.model.ScientificEquipment;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit test of the Factory Method: each factory builds its own subclass from form values. */
class ResourceFactoryTest {

    /** Valid common fields shared by every type. */
    private static Map<String, String> common(ResourceType type) {
        Map<String, String> p = new HashMap<>();
        p.put("type", type.name());
        p.put("name", "Embedded Systems Lab");
        p.put("description", "Boards and oscilloscopes");
        p.put("categoryId", "1");
        p.put("departmentId", "2");
        p.put("location", "Building E, Room 204");
        p.put("capacity", "30");
        p.put("openTime", "08:00");
        p.put("closeTime", "18:00");
        p.put("openToAll", "on");
        return p;
    }

    private static void assertCommon(Resource r) {
        assertEquals("Embedded Systems Lab", r.getName());
        assertEquals("Boards and oscilloscopes", r.getDescription());
        assertEquals(1, r.getCategoryId());
        assertEquals(2, r.getDepartmentId());
        assertEquals("Building E, Room 204", r.getLocation());
        assertEquals(30, r.getCapacity());
        assertEquals(LocalTime.of(8, 0), r.getOpenTime());
        assertEquals(LocalTime.of(18, 0), r.getCloseTime());
        assertTrue(r.isOpenToAll());
        assertEquals(ResourceStatus.AVAILABLE, r.getStatus());
    }

    @Test
    void laboratoryFromValidForm() {
        Map<String, String> p = common(ResourceType.LABORATORY);
        p.put("labNumber", "E-204");
        p.put("supervisor", "Dr. Rania");
        p.put("availableWorkstations", "25");
        p.put("supportedActivities", "Teaching, research");

        Resource r = new LaboratoryFactory().fromForm(p);

        Laboratory lab = assertInstanceOf(Laboratory.class, r);
        assertEquals(ResourceType.LABORATORY, r.getType());
        assertCommon(r);
        assertEquals("E-204", lab.getLabNumber());
        assertEquals("Dr. Rania", lab.getSupervisor());
        assertEquals(25, lab.getAvailableWorkstations());
        assertEquals("Teaching, research", lab.getSupportedActivities());
    }

    @Test
    void computerWorkstationFromValidForm() {
        Map<String, String> p = common(ResourceType.COMPUTER_WORKSTATION);
        p.put("specifications", "i9, 64 GB RAM, RTX 4090");
        p.put("installedSoftware", "MATLAB, PyTorch");
        p.put("operatingSystem", "Ubuntu 24.04");

        Resource r = new ComputerWorkstationFactory().fromForm(p);

        ComputerWorkstation cw = assertInstanceOf(ComputerWorkstation.class, r);
        assertCommon(r);
        assertEquals("i9, 64 GB RAM, RTX 4090", cw.getSpecifications());
        assertEquals("MATLAB, PyTorch", cw.getInstalledSoftware());
        assertEquals("Ubuntu 24.04", cw.getOperatingSystem());
    }

    @Test
    void scientificEquipmentFromValidForm() {
        Map<String, String> p = common(ResourceType.SCIENTIFIC_EQUIPMENT);
        p.put("model", "Zeiss Axio");
        p.put("serialNumber", "SN-123");
        p.put("usageInstructions", "Wear gloves");
        p.put("requiresTraining", "on");
        p.put("trainingNotes", "Two-hour session");

        Resource r = new ScientificEquipmentFactory().fromForm(p);

        ScientificEquipment se = assertInstanceOf(ScientificEquipment.class, r);
        assertCommon(r);
        assertEquals("Zeiss Axio", se.getModel());
        assertEquals("SN-123", se.getSerialNumber());
        assertEquals("Wear gloves", se.getUsageInstructions());
        assertTrue(se.isRequiresTraining());
        assertEquals("Two-hour session", se.getTrainingNotes());
    }

    @Test
    void meetingRoomFromValidForm() {
        Map<String, String> p = common(ResourceType.MEETING_ROOM);
        p.put("roomNumber", "M-12");
        p.put("seatingCapacity", "20");
        p.put("facilities", "Projector");

        Resource r = new MeetingRoomFactory().fromForm(p);

        MeetingRoom room = assertInstanceOf(MeetingRoom.class, r);
        assertCommon(r);
        assertEquals("M-12", room.getRoomNumber());
        assertEquals(20, room.getSeatingCapacity());
        assertEquals("Projector", room.getFacilities());
    }

    @Test
    void missingSpecificFieldsAreReportedTogetherWithCommonOnes() {
        Map<String, String> p = new HashMap<>();
        p.put("type", "LABORATORY");
        p.put("departmentId", "2");

        ValidationException e = assertThrows(ValidationException.class, () -> new LaboratoryFactory().fromForm(p));

        Map<String, String> errors = e.getFieldErrors();
        for (String field : List.of("name", "location", "capacity",
                "labNumber", "supervisor", "availableWorkstations", "supportedActivities")) {
            assertTrue(errors.containsKey(field), "expected an error on " + field + " in " + errors);
        }
    }

    @Test
    void specificLimitsAreChecked() {
        Map<String, String> p = common(ResourceType.LABORATORY);
        p.put("labNumber", "E-204");
        p.put("supervisor", "X");                    // too short
        p.put("availableWorkstations", "31");        // more than capacity 30
        p.put("supportedActivities", "Teaching");
        p.put("closeTime", "07:00");                 // before opening time

        Map<String, String> errors = assertThrows(ValidationException.class,
                () -> new LaboratoryFactory().fromForm(p)).getFieldErrors();

        assertTrue(errors.containsKey("supervisor"));
        assertTrue(errors.containsKey("availableWorkstations"));
        assertTrue(errors.containsKey("closeTime"));
        assertEquals(3, errors.size(), errors.toString());
    }

    @Test
    void capacityIsOptionalForWorkstationAndEquipment() {
        Map<String, String> p = common(ResourceType.COMPUTER_WORKSTATION);
        p.remove("capacity");
        p.remove("openTime");
        p.remove("closeTime");
        p.put("specifications", "i7");
        p.put("installedSoftware", "Office");
        p.put("operatingSystem", "Windows");

        Resource r = new ComputerWorkstationFactory().fromForm(p);

        assertNull(r.getCapacity());
        assertNull(r.getOpenTime());
        assertNull(r.getCloseTime());
    }

    @Test
    void meetingRoomCapacityDefaultsToSeatingCapacity() {
        Map<String, String> p = common(ResourceType.MEETING_ROOM);
        p.remove("capacity");
        p.put("roomNumber", "M-12");
        p.put("seatingCapacity", "16");
        p.put("facilities", "Whiteboard");

        Resource r = new MeetingRoomFactory().fromForm(p);

        assertEquals(16, r.getCapacity());
    }

    @Test
    void meetingRoomSeatingMustNotExceedCapacity() {
        Map<String, String> p = common(ResourceType.MEETING_ROOM);   // capacity 30
        p.put("roomNumber", "M-12");
        p.put("seatingCapacity", "40");
        p.put("facilities", "Whiteboard");

        Map<String, String> errors = assertThrows(ValidationException.class,
                () -> new MeetingRoomFactory().fromForm(p)).getFieldErrors();

        assertEquals(Map.of("seatingCapacity", "Cannot be more than the capacity."), errors);
    }

    @Test
    void checkboxLeftEmptyMeansFalse() {
        Map<String, String> p = common(ResourceType.SCIENTIFIC_EQUIPMENT);
        p.remove("openToAll");
        p.put("model", "M");
        p.put("serialNumber", "S");
        p.put("usageInstructions", "Read it");

        ScientificEquipment se = (ScientificEquipment) new ScientificEquipmentFactory().fromForm(p);

        assertFalse(se.isOpenToAll());
        assertFalse(se.isRequiresTraining());
    }

    @Test
    void specificAttributesHaveHumanLabelsInSpecOrder() {
        Laboratory lab = new Laboratory();
        lab.setLabNumber("E-204");
        lab.setSupervisor("Dr. Rania");
        lab.setAvailableWorkstations(25);
        lab.setSupportedActivities("Teaching");
        assertEquals(List.of("Laboratory number", "Supervisor", "Available workstations", "Supported activities"),
                List.copyOf(lab.getSpecificAttributes().keySet()));
        assertEquals("25", lab.getSpecificAttributes().get("Available workstations"));

        assertEquals(List.of("Computer specifications", "Installed software", "Operating system"),
                List.copyOf(new ComputerWorkstation().getSpecificAttributes().keySet()));
        assertEquals(List.of("Equipment model", "Serial number", "Usage instructions", "Required training"),
                List.copyOf(new ScientificEquipment().getSpecificAttributes().keySet()));
        assertEquals(List.of("Room number", "Seating capacity", "Available facilities"),
                List.copyOf(new MeetingRoom().getSpecificAttributes().keySet()));
    }

    @Test
    void toFormIsTheReverseOfFromForm() {
        Map<String, String> p = common(ResourceType.SCIENTIFIC_EQUIPMENT);
        p.put("model", "Zeiss Axio");
        p.put("serialNumber", "SN-123");
        p.put("usageInstructions", "Wear gloves");
        p.put("requiresTraining", "on");
        ScientificEquipmentFactory f = new ScientificEquipmentFactory();

        Map<String, String> form = f.toForm(f.fromForm(p));

        assertEquals(p.get("name"), form.get("name"));
        assertEquals("08:00", form.get("openTime"));
        assertEquals("on", form.get("openToAll"));
        assertEquals("on", form.get("requiresTraining"));
        assertEquals("SN-123", form.get("serialNumber"));
        assertEquals("SCIENTIFIC_EQUIPMENT", form.get("type"));
        ScientificEquipment again = (ScientificEquipment) f.fromForm(form);
        assertEquals("SN-123", again.getSerialNumber());
    }

    @Test
    void subtypeSqlUsesOnlyPlaceholders() {
        assertEquals("INSERT INTO meeting_room (room_number, seating_capacity, facilities, resource_id)"
                + " VALUES (?, ?, ?, ?)", new MeetingRoomFactory().insertSpecificSql());
        assertEquals("UPDATE meeting_room SET room_number = ?, seating_capacity = ?, facilities = ?"
                + " WHERE resource_id = ?", new MeetingRoomFactory().updateSpecificSql());
    }
}
