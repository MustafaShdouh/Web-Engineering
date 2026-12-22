package edu.se432.lrs.model;

import java.util.LinkedHashMap;

/** A meeting room resource (course spec section 4). */
public class MeetingRoom extends Resource {

    private String roomNumber;
    private int seatingCapacity;
    private String facilities;

    @Override
    public ResourceType getType() {
        return ResourceType.MEETING_ROOM;
    }

    @Override
    public LinkedHashMap<String, String> getSpecificAttributes() {
        LinkedHashMap<String, String> m = new LinkedHashMap<>();
        m.put("Room number", roomNumber);
        m.put("Seating capacity", String.valueOf(seatingCapacity));
        m.put("Available facilities", facilities);
        return m;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public int getSeatingCapacity() {
        return seatingCapacity;
    }

    public void setSeatingCapacity(int seatingCapacity) {
        this.seatingCapacity = seatingCapacity;
    }

    public String getFacilities() {
        return facilities;
    }

    public void setFacilities(String facilities) {
        this.facilities = facilities;
    }
}
