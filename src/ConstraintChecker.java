import java.util.*;

/** Applies the timetable's hard rules to a proposed consecutive block. */
public class ConstraintChecker {
    private final Timetable timetable;
    private final List<SpecialRequest> requests;

    public ConstraintChecker(Timetable timetable, List<SpecialRequest> requests) {
        this.timetable = timetable;
        this.requests = requests;
    }

    public List<String> checkHard(Session session, TimeSlot slot, Room room) {
        List<String> problems = checkTime(session, slot);
        problems.addAll(checkRoom(session, slot, room));
        return problems;
    }

    List<String> checkTime(Session session, TimeSlot slot) {
        List<String> problems = new ArrayList<>();
        Course course = session.getCourse();
        if (slot.getDuration() != session.getDuration()) {
            problems.add("HC-04 block duration must match the session");
        }
        if (!course.getInstructor().isAvailable(slot)) {
            problems.add("HC-07 instructor " + course.getInstructor().getId() + " is unavailable");
        }
        for (SpecialRequest request : requests) {
            if (request.isMandatoryFor(session, "FIXED_TIME")
                    && !slot.sameInterval(TimeSlot.parse(request.getValue()))) {
                problems.add("HC-08 fixed interval is " + request.getValue());
            }
        }
        for (Session other : timetable.getSessions()) {
            if (other == session || !other.isAssigned() || !other.getAssignedSlot().overlapsWith(slot)) {
                continue;
            }
            if (other.getCourse().getInstructor().getId().equals(course.getInstructor().getId())) {
                problems.add("HC-01 instructor already teaching " + other.getId());
            }
            if (other.getCourse().getYear() == course.getYear()) {
                problems.add("HC-03 year group already attending " + other.getId());
            }
        }
        return problems;
    }

    List<String> checkRoom(Session session, TimeSlot slot, Room room) {
        List<String> problems = new ArrayList<>();
        if (!room.isSuitableFor(session)) {
            if (room.getCapacity() < session.getCourse().getStudents()) {
                problems.add("HC-05 insufficient room capacity");
            }
            if (!room.getType().equals(session.getRequiredRoomType())) {
                problems.add("HC-06 wrong room type");
            }
        }
        if (!room.isAvailable(slot)) {
            problems.add("HC-09 room unavailable");
        }
        for (SpecialRequest request : requests) {
            if (request.isMandatoryFor(session, "SPECIFIC_ROOM") && !request.getValue().equals(room.getId())) {
                problems.add("mandatory room is " + request.getValue());
            }
        }
        for (Session other : timetable.getSessions()) {
            if (other != session && other.isAssigned() && other.getAssignedRoom().getId().equals(room.getId())
                    && other.getAssignedSlot().overlapsWith(slot)) {
                problems.add("HC-02 room already occupied by " + other.getId());
            }
        }
        return problems;
    }

    public List<String> checkSoft(Session session, TimeSlot slot, Room room) {
        List<String> warnings = new ArrayList<>();
        Instructor teacher = session.getCourse().getInstructor();
        if (!teacher.prefers(slot)) {
            warnings.add("SC-02 outside the preferred hours of " + teacher.getName());
        }
        boolean allowLabFirst = false;
        for (SpecialRequest request : requests) {
            if (request.isMandatory() || !request.getSessionId().equals(session.getId())) {
                continue;
            }
            switch (request.getRequestType()) {
                case "LAB_BEFORE_THEORY" -> allowLabFirst = true;
                case "FIXED_TIME" -> {
                    if (!slot.sameInterval(TimeSlot.parse(request.getValue()))) {
                        warnings.add("Preferred time " + request.getValue() + " was not used");
                    }
                }
                case "SPECIFIC_ROOM" -> {
                    if (!room.getId().equals(request.getValue())) {
                        warnings.add("Placed outside preferred room " + request.getValue());
                    }
                }
            }
        }
        int previousEnd = -1;
        for (Session other : timetable.getSessions()) {
            if (other == session || other.getCourse().getYear() != session.getCourse().getYear()) {
                continue;
            }
            boolean pairedTheory = other.getId().equals(session.getCourse().getCode() + "-T");
            if (!allowLabFirst && pairedTheory && session.getRequiredRoomType().equals("Laboratory")) {
                if (!other.isAssigned()) {
                    warnings.add("SC-01 theory session is unassigned");
                } else {
                    TimeSlot theory = other.getAssignedSlot();
                    if (theory.getDay() > slot.getDay() || (theory.getDay() == slot.getDay()
                            && theory.getStartHour() + theory.getDuration() > slot.getStartHour())) {
                        warnings.add("SC-01 lab precedes the end of its theory session");
                    }
                }
            }
            if (other.isAssigned() && other.getAssignedSlot().getDay() == slot.getDay()) {
                TimeSlot earlier = other.getAssignedSlot();
                int end = earlier.getStartHour() + earlier.getDuration();
                if (end <= slot.getStartHour()) {
                    previousEnd = Math.max(previousEnd, end);
                }
            }
        }
        if (previousEnd >= 0 && previousEnd < slot.getStartHour()) {
            int gap = slot.getStartHour() - previousEnd;
            warnings.add("SC-03 year-group gap before this block: " + gap + " h");
        }
        return warnings;
    }
}
