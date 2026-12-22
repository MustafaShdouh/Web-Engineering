package edu.se432.lrs.factory;

import edu.se432.lrs.model.MeetingRoom;
import edu.se432.lrs.model.Resource;
import edu.se432.lrs.model.ResourceType;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Creates {@link MeetingRoom} objects. Capacity is required for a meeting room, but when it is left
 * empty it defaults to the seating capacity; when both are given, seating must not exceed capacity.
 */
public class MeetingRoomFactory extends ResourceFactory {

    @Override
    protected Resource createResource() {
        return new MeetingRoom();
    }

    @Override
    public ResourceType getType() {
        return ResourceType.MEETING_ROOM;
    }

    @Override
    protected void fillSpecific(Resource r, Map<String, String> p, Map<String, String> errors) {
        MeetingRoom room = (MeetingRoom) r;
        room.setRoomNumber(text(p, errors, "roomNumber", 1, 20, true));
        Integer seating = integer(p, errors, "seatingCapacity", 1, true);
        if (seating != null) {
            room.setSeatingCapacity(seating);
            if (room.getCapacity() == null && !errors.containsKey("capacity")) {
                room.setCapacity(seating);
            } else if (room.getCapacity() != null && seating > room.getCapacity()) {
                errors.put("seatingCapacity", "Cannot be more than the capacity.");
            }
        }
        room.setFacilities(text(p, errors, "facilities", 2, 2000, true));
    }

    @Override
    protected void mapSpecific(Resource r, ResultSet rs) throws SQLException {
        MeetingRoom room = (MeetingRoom) r;
        room.setRoomNumber(rs.getString("room_number"));
        room.setSeatingCapacity(rs.getInt("seating_capacity"));
        room.setFacilities(rs.getString("facilities"));
    }

    @Override
    protected void formSpecific(Resource r, Map<String, String> f) {
        MeetingRoom room = (MeetingRoom) r;
        f.put("roomNumber", room.getRoomNumber());
        f.put("seatingCapacity", String.valueOf(room.getSeatingCapacity()));
        f.put("facilities", room.getFacilities());
    }

    @Override
    protected String specificTable() {
        return "meeting_room";
    }

    @Override
    protected List<String> specificColumns() {
        return List.of("room_number", "seating_capacity", "facilities");
    }

    @Override
    public int bindSpecific(PreparedStatement ps, int i, Resource r) throws SQLException {
        MeetingRoom room = (MeetingRoom) r;
        ps.setString(i++, room.getRoomNumber());
        ps.setInt(i++, room.getSeatingCapacity());
        ps.setString(i++, room.getFacilities());
        return i;
    }
}
