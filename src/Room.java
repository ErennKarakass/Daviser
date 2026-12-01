import java.util.*;

/** Stores room type, capacity and unavailable hours. */
public class Room {
    private String id;
    private String type;
    private int capacity;
    private List<TimeSlot> unavailableSlots;

    public Room(String id, String type, int capacity) {
        this.id = id; this.type = type; this.capacity = capacity; unavailableSlots = new ArrayList<>();
    }
    public Room(String id, String type, int capacity, List<TimeSlot> unavailableSlots) {
        this(id, type, capacity);
        this.unavailableSlots.addAll(unavailableSlots);
    }
    public String getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public int getCapacity() {
        return capacity;
    }

    public boolean isSuitableFor(Session session) {
        return type.equals(session.getRequiredRoomType()) && capacity >= session.getCourse().getStudents();
    }

    public boolean isAvailable(TimeSlot slot) {
        for (TimeSlot unavailable : unavailableSlots) {
            if (unavailable.overlapsWith(slot)) {
                return false;
            }
        }
        return true;
    }
}
