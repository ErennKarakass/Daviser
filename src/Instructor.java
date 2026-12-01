import java.util.*;

/** Stores an instructor's identity, unavailable hours and preferred teaching hours. */
public class Instructor {
    private String id;
    private String name;
    private List<TimeSlot> unavailableSlots;
    private List<TimeSlot> preferredSlots;

    public Instructor(String id, String name) {
        this(id, name, List.of(), List.of());
    }

    public Instructor(String id, String name, List<TimeSlot> unavailableSlots, List<TimeSlot> preferredSlots) {
        this.id = id;
        this.name = name;
        this.unavailableSlots = List.copyOf(unavailableSlots);
        this.preferredSlots = List.copyOf(preferredSlots);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isAvailable(TimeSlot slot) {
        for (TimeSlot unavailable : unavailableSlots) {
            if (unavailable.overlapsWith(slot)) {
                return false;
            }
        }
        return true;
    }

    public boolean prefers(TimeSlot slot) {
        for (TimeSlot preferred : preferredSlots) {
            int preferredEnd = preferred.getStartHour() + preferred.getDuration();
            int slotEnd = slot.getStartHour() + slot.getDuration();
            if (preferred.getDay() == slot.getDay()
                    && preferred.getStartHour() <= slot.getStartHour() && slotEnd <= preferredEnd) {
                return true;
            }
        }
        return preferredSlots.isEmpty();
    }
}
